package com.igor.atalhos

import android.app.Application
import android.content.ComponentName
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.drawable.BitmapDrawable
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** O ícone vem da activity de launcher (o original), não do <application> genérico. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class PmIconTest {
    private fun solid(c: Int) = BitmapDrawable(Bitmap.createBitmap(48, 48, Bitmap.Config.ARGB_8888).also { it.eraseColor(c) })

    @Test fun launcherActivityIconWinsOverApplicationIcon() {
        val ctx = ApplicationProvider.getApplicationContext<Application>()
        val pm = ctx.packageManager
        val spm = shadowOf(pm)
        val comp = ComponentName("com.exemplo.app", "com.exemplo.app.Main")
        val ai = ApplicationInfo().apply { packageName = "com.exemplo.app"; enabled = true }
        val act = ActivityInfo().apply { packageName = "com.exemplo.app"; name = "com.exemplo.app.Main"; applicationInfo = ai; exported = true }
        val pi = PackageInfo().apply { packageName = "com.exemplo.app"; applicationInfo = ai; activities = arrayOf(act) }
        spm.installPackage(pi)
        spm.addActivityIfNotPresent(comp)
        val ri = android.content.pm.ResolveInfo().apply { activityInfo = act }
        spm.addResolveInfoForIntent(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setPackage("com.exemplo.app"), ri)
        spm.setApplicationIcon("com.exemplo.app", solid(Color.rgb(200, 200, 200)))   // genérico
        spm.addActivityIcon(comp, solid(Color.rgb(220, 20, 60)))                       // o ícone de verdade
        val d = PmAppSource(ctx).icon("com.exemplo.app")
        assertNotNull(d)
        val b = (d as BitmapDrawable).bitmap
        assertEquals(Color.rgb(220, 20, 60), b.getPixel(10, 10))
    }
}
