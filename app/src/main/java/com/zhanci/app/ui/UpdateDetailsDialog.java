package com.zhanci.app.ui;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.TextView;

import com.zhanci.app.R;
import com.zhanci.app.util.Anim;
import com.zhanci.app.util.UpdateChecker;
import com.zhanci.app.util.UpdateStoryContent;

/** 暗色更新详情弹窗：版本、更新内容、校验说明与操作按钮。 */
public final class UpdateDetailsDialog {

    public interface Listener {
        void onDownload();
    }

    private final Dialog dialog;

    public UpdateDetailsDialog(final Activity activity, UpdateChecker.Result result,
                               UpdateStoryContent content, final Listener listener) {
        dialog = new Dialog(activity);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(R.layout.dialog_update_details);
        dialog.setCanceledOnTouchOutside(true);
        dialog.setCancelable(true);

        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            WindowManager.LayoutParams lp = window.getAttributes();
            lp.width = ViewGroup.LayoutParams.MATCH_PARENT;
            lp.height = ViewGroup.LayoutParams.WRAP_CONTENT;
            lp.gravity = Gravity.BOTTOM;
            lp.dimAmount = 0.62f;
            window.setAttributes(lp);
        }

        TextView version = dialog.findViewById(R.id.tv_update_dialog_version);
        version.setText(result.latestTag == null ? "" : result.latestTag);

        TextView notesView = dialog.findViewById(R.id.tv_update_dialog_notes);
        String notes = result.notes == null ? "" : result.notes.trim();
        notes = notes.replace("#", "").replace("*", "").replace("`", "");
        notes = notes.replaceAll("\\n{2,}", "\\n").trim();
        if (notes.isEmpty()) {
            notes = "这次更新没有附带额外说明。";
        }
        notesView.setText(notes);

        TextView storyTitle = dialog.findViewById(R.id.tv_update_dialog_story_title);
        TextView storyBody = dialog.findViewById(R.id.tv_update_dialog_story);
        if (content != null && !content.story.isEmpty()) {
            storyTitle.setText(content.title);
            storyBody.setText(content.story);
        } else {
            storyTitle.setVisibility(View.GONE);
            storyBody.setVisibility(View.GONE);
        }

        View close = dialog.findViewById(R.id.btn_update_dialog_close);
        View later = dialog.findViewById(R.id.btn_update_dialog_later);
        View download = dialog.findViewById(R.id.btn_update_dialog_download);
        close.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dialog.dismiss();
            }
        });
        later.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dialog.dismiss();
            }
        });
        download.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dialog.dismiss();
                if (listener != null) {
                    listener.onDownload();
                }
            }
        });
        Anim.pressFeedback(0.95f, close, later, download);
    }

    public void show() {
        if (dialog != null && !dialog.isShowing()) {
            dialog.show();
        }
    }
}
