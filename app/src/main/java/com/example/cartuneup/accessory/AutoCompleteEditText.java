package com.example.cartuneup.accessory;

import android.content.Context;
import android.util.AttributeSet;
import android.view.ViewGroup;

import androidx.appcompat.widget.AppCompatAutoCompleteTextView;

public class AutoCompleteEditText extends AppCompatAutoCompleteTextView {
    private boolean isPerformingFilter = false;

    public AutoCompleteEditText(Context context) {
        super(context);
    }

    public AutoCompleteEditText(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    public AutoCompleteEditText(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
    }

    @Override
    public boolean enoughToFilter() {
        return true;
    }

    @Override
    protected void performFiltering(CharSequence text, int keyCode) {
        isPerformingFilter = true;
        super.performFiltering(text, keyCode);
    }

    @Override
    public void onFilterComplete(int count) {
        isPerformingFilter = false;
        super.onFilterComplete(count);
    }

    public boolean isPerformingFilter() {
        return isPerformingFilter;
    }
}
