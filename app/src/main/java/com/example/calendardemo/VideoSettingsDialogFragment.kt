package com.example.calendardemo

import android.app.Dialog
import android.os.Bundle
import android.view.Gravity
import android.view.WindowManager
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.FragmentManager

class VideoSettingsDialogFragment : DialogFragment() {

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val dialog = Dialog(requireContext())
        val view = layoutInflater.inflate(
            R.layout.dialog_video_settings,
            null
        )

        dialog.setContentView(view)

        return dialog
    }

    override fun onStart() {
        super.onStart()

        dialog?.window?.apply {
            setBackgroundDrawableResource(android.R.color.transparent)
            setLayout(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.WRAP_CONTENT
            )
            setGravity(Gravity.BOTTOM)
        }
    }

    companion object {
        fun show(fragmentManager: FragmentManager) {
            VideoSettingsDialogFragment().show(
                fragmentManager,
                "VideoSettingsDialog"
            )
        }
    }
}