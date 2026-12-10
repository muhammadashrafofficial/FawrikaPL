package com.example.fawrikapl.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * ريسيفر داخلي لزرار التحديث في الودجت.
 * exported=false عشان أي تطبيق تاني ميعرفش يبعته.
 */
class WidgetRefreshReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != LivePointsWidgetProvider.ACTION_REFRESH_WIDGET) return
        // إعادة رسم من الـsnapshot المحفوظ، مفيش حساب ولا طلب شبكة هنا
        LivePointsWidgetProvider.updateAllWidgets(context)
    }
}
