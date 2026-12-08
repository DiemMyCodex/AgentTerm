package com.termux.state

import android.system.Os
import com.termux.shared.termux.TermuxConstants
import java.io.File
import java.io.IOException

/**
 * Installs an APT DPkg::Pre-Install-Pkgs hook and dpkg wrapper inside $PREFIX so
 * upstream com.termux .deb archives relocate cleanly to com.aiterm (exact 10-byte match).
 */
object PrefixRelocator {
    private const val PKG_OLD = "com.termux"
    private const val PKG_NEW = "com.aiterm"
    private const val MARKER_FILE = "libexec/agentterm/.relocator_v2"

    @Synchronized
    fun ensureInstalled(
        prefixPath: String = TermuxConstants.TERMUX_PREFIX_DIR_PATH,
        cacheBasePath: String = "/data/data/$PKG_NEW/cache"
    ) {
        val prefix = File(prefixPath)
        if (!prefix.isDirectory) return

        val libexecDir = File(prefix, "libexec/agentterm").apply { mkdirs() }
        val aptConfDir = File(prefix, "etc/apt/apt.conf.d").apply { mkdirs() }

        val hookFile = File(aptConfDir, "99agentterm-relocate")
        val relocatorFile = File(libexecDir, "relocate-debs")
        val dpkgBin = File(prefix, "bin/dpkg")
        val dpkgReal = File(prefix, "bin/dpkg.distrib")
        val marker = File(prefix, MARKER_FILE)

        val needsWrite = !marker.exists() || !hookFile.exists() || !relocatorFile.exists()
        val needsDpkgWrap = dpkgBin.exists() && isElfBinary(dpkgBin)
        if (!needsWrite && !needsDpkgWrap) return

        writeTextExecutable(relocatorFile, buildRelocatorScript(prefixPath), executable = true)
        val hookBody = buildString {
            append("// Managed by AgentTerm.\n")
            append("DPkg::Pre-Install-Pkgs { \"")
            append(prefixPath)
            append("/libexec/agentterm/relocate-debs --apt\"; };\n")
        }
        writeTextExecutable(hookFile, hookBody, executable = false)

        if (needsDpkgWrap) {
            if (dpkgReal.exists()) dpkgReal.delete()
            if (dpkgBin.renameTo(dpkgReal)) {
                writeTextExecutable(
                    dpkgBin,
                    buildDpkgWrapperScript(prefixPath, cacheBasePath),
                    executable = true
                )
            }
        }
        marker.writeText("v2\n")
    }

    private fun writeTextExecutable(file: File, content: String, executable: Boolean) {
        file.parentFile?.mkdirs()
        file.writeText(content)
        try {
            Os.chmod(file.absolutePath, if (executable) 0b111_101_101 else 0b110_100_100)
        } catch (_: Throwable) {
            if (executable) file.setExecutable(true, false)
        }
    }

    private fun isElfBinary(file: File): Boolean = try {
        file.inputStream().use { stream ->
            val magic = ByteArray(4)
            stream.read(magic) == 4 &&
                magic[0] == 0x7f.toByte() &&
                magic[1] == 'E'.code.toByte() &&
                magic[2] == 'L'.code.toByte() &&
                magic[3] == 'F'.code.toByte()
        }
    } catch (_: IOException) {
        false
    }

    fun buildRelocatorScript(prefixPath: String): String = """
        |#!$prefixPath/bin/sh
        |OLD='$PKG_OLD'
        |NEW='$PKG_NEW'
        |export LC_ALL=C
        |umask 022
        |TMP="${'$'}{TMPDIR:-$prefixPath/tmp}"
        |mkdir -p "${'$'}TMP"
        |SED_PROG='s/com\.termux\.termuxam/\x01om.termux.termuxam/g;'
        |SED_PROG="${'$'}SED_PROG s/com\.termux\.x11\./\x01om.termux.x11./g;"
        |SED_PROG="${'$'}SED_PROG s/com\.termux/$PKG_NEW/g;"
        |SED_PROG="${'$'}SED_PROG s/\x01om\.termux/com.termux/g"
        |APT_MODE=0
        |[ "${'$'}{1:-}" = "--apt" ] && APT_MODE=1
        |
        |relocate_deb() {
        |    work=${'$'}(mktemp -d "${'$'}TMP/aiterm-deb.XXXXXX") || return 1
        |    if ! dpkg-deb -R "${'$'}1" "${'$'}work/pkg"; then rm -rf "${'$'}work"; return 1; fi
        |    if [ ! -d "${'$'}work/pkg/data/data/${'$'}OLD" ] && ! grep -rqF "${'$'}OLD" "${'$'}work/pkg" 2>/dev/null; then
        |        rm -rf "${'$'}work"; return 0
        |    fi
        |    echo "AgentTerm: adapting ${'$'}{1##*/} for ${'$'}NEW"
        |    if [ -d "${'$'}work/pkg/data/data/${'$'}OLD" ]; then
        |        mv "${'$'}work/pkg/data/data/${'$'}OLD" "${'$'}work/pkg/data/data/${'$'}NEW" || {
        |            rm -rf "${'$'}work"; return 1
        |        }
        |    fi
        |    grep -rlF "${'$'}OLD" "${'$'}work/pkg" 2>/dev/null > "${'$'}work/files"
        |    while IFS= read -r f; do
        |        case "${'$'}f" in *.apk|*.jar|*.zip|*.aar|*.whl|*.dex|*.jmod) continue ;; esac
        |        [ -L "${'$'}f" ] && continue
        |        [ -w "${'$'}f" ] || chmod u+w "${'$'}f"
        |        sed -i "${'$'}SED_PROG" "${'$'}f" || { rm -rf "${'$'}work"; return 1; }
        |    done < "${'$'}work/files"
        |    find "${'$'}work/pkg" -type l > "${'$'}work/links"
        |    while IFS= read -r l; do
        |        t=${'$'}(readlink "${'$'}l")
        |        case "${'$'}t" in
        |            *"${'$'}OLD"*)
        |                nt=${'$'}(printf '%s' "${'$'}t" | sed "${'$'}SED_PROG")
        |                ln -sfn "${'$'}nt" "${'$'}l" || { rm -rf "${'$'}work"; return 1; }
        |                ;;
        |        esac
        |    done < "${'$'}work/links"
        |    if [ -f "${'$'}work/pkg/DEBIAN/md5sums" ]; then
        |        ( cd "${'$'}work/pkg" && cut -c35- DEBIAN/md5sums | xargs -r -d '\n' md5sum ) > "${'$'}work/md5sums" &&
        |            mv -f "${'$'}work/md5sums" "${'$'}work/pkg/DEBIAN/md5sums"
        |    fi
        |    chmod 0755 "${'$'}work/pkg/DEBIAN"
        |    for s in preinst postinst prerm postrm config; do
        |        [ -f "${'$'}work/pkg/DEBIAN/${'$'}s" ] && chmod 0755 "${'$'}work/pkg/DEBIAN/${'$'}s"
        |    done
        |    if ! dpkg-deb --nocheck --root-owner-group -Zgzip -z1 -b "${'$'}work/pkg" "${'$'}work/out.deb" >/dev/null; then
        |        rm -rf "${'$'}work"; return 1
        |    fi
        |    mv -f "${'$'}work/out.deb" "${'$'}1"
        |    status=${'$'}?
        |    rm -rf "${'$'}work"
        |    return ${'$'}status
        |}
        |
        |fail=0
        |while IFS= read -r deb; do
        |    case "${'$'}deb" in *.deb) ;; *) continue ;; esac
        |    [ -f "${'$'}deb" ] || continue
        |    if [ "${'$'}APT_MODE" = 1 ]; then
        |        case "${'$'}deb" in */cache/apt/archives/*) ;; *) continue ;; esac
        |    fi
        |    relocate_deb "${'$'}deb" || { echo "AgentTerm: could not adapt ${'$'}deb" >&2; fail=1; }
        |done
        |exit ${'$'}fail
        |""".trimMargin()

    fun buildDpkgWrapperScript(prefixPath: String, cacheBasePath: String): String = """
        |#!$prefixPath/bin/sh
        |REAL='$prefixPath/bin/dpkg.distrib'
        |RELOCATOR='$prefixPath/libexec/agentterm/relocate-debs'
        |locked=0
        |[ -n "${'$'}{DPKG_FRONTEND_LOCKED:-}" ] && locked=1
        |
        |needs() {
        |    [ -f "${'$'}1" ] || return 1
        |    case "${'$'}1" in *.deb) ;; *) return 1 ;; esac
        |    if [ "${'$'}locked" = 1 ]; then
        |        target=${'$'}(readlink -f "${'$'}1" 2>/dev/null || printf '%s' "${'$'}1")
        |        case "${'$'}target" in $cacheBasePath/apt/archives/*|*/cache/apt/archives/*) return 1 ;; esac
        |    fi
        |    return 0
        |}
        |
        |install=0
        |for a in "${'$'}@"; do
        |    case "${'$'}a" in
        |        --install|--unpack) install=1 ;;
        |        --*) ;;
        |        -?*) case "${'$'}a" in *[i]*) install=1 ;; esac ;;
        |    esac
        |done
        |found=0
        |if [ "${'$'}install" = 1 ]; then
        |    for a in "${'$'}@"; do
        |        if needs "${'$'}a"; then found=1; break; fi
        |    done
        |fi
        |[ "${'$'}found" = 1 ] || exec "${'$'}REAL" "${'$'}@"
        |
        |TMP="${'$'}{TMPDIR:-$prefixPath/tmp}"
        |work=${'$'}(mktemp -d "${'$'}TMP/aiterm-dpkg.XXXXXX") || exit 1
        |trap 'rm -rf "${'$'}work"' EXIT
        |n=0
        |for a in "${'$'}@"; do
        |    shift
        |    if needs "${'$'}a"; then
        |        n=${'$'}((n + 1))
        |        adapted="${'$'}work/${'$'}n-${'$'}{a##*/}"
        |        cp "${'$'}a" "${'$'}adapted" && printf '%s\n' "${'$'}adapted" | "${'$'}RELOCATOR" >&2 || exit 1
        |        set -- "${'$'}@" "${'$'}adapted"
        |    else
        |        set -- "${'$'}@" "${'$'}a"
        |    fi
        |done
        |exec "${'$'}REAL" "${'$'}@"
        |""".trimMargin()
}
