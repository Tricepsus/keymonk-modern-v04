package com.keymonkmodern.dualswipe;

import android.inputmethodservice.InputMethodService;
import android.view.View;
import android.view.inputmethod.InputConnection;
import android.view.KeyEvent;

public class DualSwipeImeService extends InputMethodService {
    private DualSwipeKeyboardView keyboardView;

    @Override
    public View onCreateInputView() {
        keyboardView = new DualSwipeKeyboardView(this);
        return keyboardView;
    }

    public void commitText(String text) {
        InputConnection ic = getCurrentInputConnection();
        if (ic != null) ic.commitText(text, 1);
    }

    public void deleteOne() {
        InputConnection ic = getCurrentInputConnection();
        if (ic != null) {
            CharSequence selected = ic.getSelectedText(0);
            if (selected != null && selected.length() > 0) ic.commitText("", 1);
            else ic.deleteSurroundingText(1, 0);
        }
    }

    public void enter() {
        InputConnection ic = getCurrentInputConnection();
        if (ic != null) ic.sendKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER));
    }
}
