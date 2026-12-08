package com.termux.view;

public final class ControlCharMapper {

    private ControlCharMapper() {
    }

    public static int applyCtrl(int codePoint) {
        if (codePoint >= 'a' && codePoint <= 'z') {
            return codePoint - 'a' + 1;
        }
        if (codePoint >= 'A' && codePoint <= 'Z') {
            return codePoint - 'A' + 1;
        }
        switch (codePoint) {
            case ' ':
            case '2':
                return 0;
            case '[':
            case '3':
                return 27;
            case '\\':
            case '4':
                return 28;
            case ']':
            case '5':
                return 29;
            case '^':
            case '6':
                return 30;
            case '_':
            case '7':
            case '/':
                return 31;
            case '8':
                return 127;
            default:
                return codePoint;
        }
    }
}
