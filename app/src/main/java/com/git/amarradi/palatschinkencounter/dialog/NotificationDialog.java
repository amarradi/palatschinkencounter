package com.git.amarradi.palatschinkencounter.dialog;

import android.app.Dialog;
import android.content.Context;
import android.content.DialogInterface;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatDialogFragment;

import com.git.amarradi.palatschinkencounter.R;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

public class NotificationDialog extends AppCompatDialogFragment {
    private NotificationDialogListener listener;
    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(requireActivity());
        builder.setTitle(getResources().getString(R.string.notification))
                .setIcon(R.drawable.outline_info_24)
                .setMessage(getResources().getString(R.string.portionstoosmall))
                .setPositiveButton(getResources().getString(R.string.OK),
                        new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface dialog, int which) {
                            }
                        });

        return builder.create();
    }

    @Override
    public void onAttach(@NonNull Context context) {
        super.onAttach(context);
        try {
            listener = (NotificationDialogListener) context;
        } catch (ClassCastException e) {
            throw new ClassCastException(context.toString());
        }
    }

    public interface NotificationDialogListener {
        void onOKClicked();
    }

}
