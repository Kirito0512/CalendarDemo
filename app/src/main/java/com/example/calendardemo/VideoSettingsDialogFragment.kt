package com.example.calendardemo

import android.app.Dialog
import android.os.Bundle
import android.view.Gravity
import android.view.WindowManager
import androidx.appcompat.widget.SwitchCompat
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

        view.findViewById<SwitchCompat>(
            R.id.switchFloatingWindow
        ).apply {
            // 明确设置自定义 Drawable
            thumbDrawable = androidx.appcompat.content.res.AppCompatResources
                .getDrawable(context, R.drawable.switch_thumb)

            trackDrawable = androidx.appcompat.content.res.AppCompatResources
                .getDrawable(context, R.drawable.switch_track)

            // 禁止主题 Tint 覆盖自定义颜色
            thumbTintList = null
            trackTintList = null

            // 测试开启状态
            isChecked = true
            refreshDrawableState()
        }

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