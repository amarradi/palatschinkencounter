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

public class WipeDataDialog extends AppCompatDialogFragment {
    private WipeDialogListener listener;

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(requireActivity());
        builder.setTitle(getResources().getString(R.string.attention))
                .setIcon(R.drawable.logo_psc_512_transparent)
                .setMessage(getResources().getString(R.string.resetMessage))
                .setNegativeButton(getResources().getString(R.string.cancel),

                        new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface dialog, int which) {

                            }
                        })
                .setPositiveButton(getResources().getString(R.string.resetOK),

                        new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        listener.onYesClicked();
                    }
                });
        return builder.create();
    }

    @Override
    public void onAttach(@NonNull Context context) {
        super.onAttach(context);
        try {
            listener = (WipeDialogListener) context;
        } catch (ClassCastException e) {
            throw new ClassCastException(context.toString());
        }
    }

    public interface WipeDialogListener {
        void onYesClicked();
    }
}