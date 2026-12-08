package com.termux.view;

/**
 * Tracks active IME composing text and computes minimal backspace/append diffs
 * against code points already written live to the terminal PTY.
 */
public final class TerminalComposingTracker {

    public static final class Diff {
        public final int deleteCodePoints;
        public final String appendText;

        public Diff(int deleteCodePoints, String appendText) {
            this.deleteCodePoints = deleteCodePoints;
            this.appendText = appendText;
        }
    }

    private String mComposingText = "";

    public String getComposingText() {
        return mComposingText;
    }

    public void reset() {
        mComposingText = "";
    }

    public Diff updateTo(CharSequence target) {
        String next = target == null ? "" : target.toString();
        int oldLen = mComposingText.length();
        int newLen = next.length();
        int commonEnd = 0;

        while (commonEnd < oldLen && commonEnd < newLen) {
            int cpOld = Character.codePointAt(mComposingText, commonEnd);
            int cpNew = Character.codePointAt(next, commonEnd);
            if (cpOld != cpNew) break;
            commonEnd += Character.charCount(cpOld);
        }

        int deleteCount = Character.codePointCount(mComposingText, commonEnd, oldLen);
        String append = next.substring(commonEnd);
        mComposingText = next;
        return new Diff(deleteCount, append);
    }

    public Diff commit(CharSequence finalText) {
        Diff diff = updateTo(finalText);
        mComposingText = "";
        return diff;
    }

    public void syncAfterDeleteSurrounding(CharSequence remainingEditable) {
        mComposingText = remainingEditable == null ? "" : remainingEditable.toString();
    }
}
