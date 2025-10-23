package edu.harvard.cs50.chatty;

import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.PopupWindow;

public class Popup {

    private PopupWindow popupWindow;
    private View view;
    private View popupView;

    Popup(View view, int resource) {
        int width = LinearLayout.LayoutParams.MATCH_PARENT;
        int height = LinearLayout.LayoutParams.MATCH_PARENT;
        LayoutInflater inflater = (LayoutInflater) view.getContext().getSystemService(view.getContext().LAYOUT_INFLATER_SERVICE);
        popupView = inflater.inflate(resource, null);
        popupWindow = new PopupWindow(popupView, width, height, true);
        popupWindow.setBackgroundDrawable(new ColorDrawable(Color.rgb(211, 211, 211)));
        this.view = view;
    }

    public void showPopup() {
        if (view != null) {
            popupWindow.showAtLocation(view, Gravity.CENTER, 0, 0);
        }
    }

    public void closePopup() {
        popupWindow.dismiss();
    }

    public View getPopupView() {
        return popupView;
    }

    public PopupWindow getPopupWindow() {
        return popupWindow;
    }
}
