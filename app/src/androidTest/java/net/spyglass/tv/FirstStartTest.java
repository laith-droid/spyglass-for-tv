package net.spyglass.tv;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.content.Intent;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.uiautomator.By;
import androidx.test.uiautomator.BySelector;
import androidx.test.uiautomator.UiDevice;
import androidx.test.uiautomator.UiObject2;
import androidx.test.uiautomator.Until;
import java.io.File;
import java.io.IOException;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * From the first start to a title, with only the keys of a TV remote. Needs a Spyglass demo that the TV can
 * reach: `-Pandroid.testInstrumentationRunnerArguments.server=10.0.2.2:5173` (the emulator's name for its host).
 */
@RunWith(AndroidJUnit4.class)
public class FirstStartTest {
    private static final long SLOW = 90_000;
    private final UiDevice tv = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation());

    @Test
    public void addressThenSpyglassThenMenu() throws Exception {
        Context app = ApplicationProvider.getApplicationContext();
        app.startActivity(app.getPackageManager().getLeanbackLaunchIntentForPackage(app.getPackageName())
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));

        // A public build knows no address, so it asks.
        see(By.text("Welcome aboard"), 30_000);
        shot("1-address");
        type("http://spyglass.example.com");
        see(By.textStartsWith("Use the https:// address"), 15_000);
        shot("2-refused");

        type(InstrumentationRegistry.getArguments().getString("server", "10.0.2.2:5173"));
        see(By.textContains("watching"), SLOW);
        shot("3-who-is-watching");

        // Straight in with Select, then the arrows move through the rows.
        tv.pressDPadCenter();
        see(By.textContains("Trending"), SLOW);
        settle();
        shot("4-home");
        tv.pressDPadRight();
        settle();
        shot("5-moved-right");
        tv.pressDPadCenter();
        see(By.textContains("Made-up Pictures"), SLOW);
        settle();
        shot("6-title");

        // One press of Back goes one level up inside Spyglass; it does not open the app's own menu.
        tv.pressBack();
        see(By.textContains("Trending"), 30_000);
        assertNull(tv.findObject(By.text("Change server")));

        tv.executeShellCommand("input keyevent --longpress KEYCODE_BACK");
        see(By.text("Change server"), 15_000);
        shot("7-menu");
        tv.pressDPadDown();
        tv.pressDPadCenter();
        see(By.text("Welcome aboard"), 15_000);

        // A server that is not there keeps the person on this screen, with a reason.
        type("http://localhost:1");
        see(By.textStartsWith("Can't reach that address"), 30_000);

        // Back to Spyglass as it was, and out of it: Back opens the side menu, then the question. Close closes.
        tv.pressBack();
        see(By.textContains("Trending"), SLOW);
        settle();
        tv.pressBack();
        settle();
        tv.pressBack();
        see(By.text("Close Spyglass?"), 15_000);
        shot("8-close");
        tv.pressDPadRight();
        settle();
        tv.pressDPadCenter();
        assertTrue("Close did not close the app", tv.wait(Until.gone(By.pkg(app.getPackageName())), 10_000));
    }

    private void type(String address) {
        UiObject2 box = see(By.clazz("android.widget.EditText"), 15_000);
        box.setText(address);
        see(By.text("Connect"), 15_000).click();
    }

    private UiObject2 see(BySelector what, long wait) {
        UiObject2 found = tv.wait(Until.findObject(what), wait);
        if (found == null) {
            shot("missing");
            try {
                tv.dumpWindowHierarchy(new File(folder(), "missing.xml"));
            } catch (IOException e) {
                // The picture has to do.
            }
        }
        assertNotNull("Not on the screen: " + what, found);
        return found;
    }

    private void settle() throws InterruptedException {
        tv.waitForIdle();
        Thread.sleep(1500);
    }

    private static File folder() {
        File folder = new File(ApplicationProvider.<Context>getApplicationContext().getExternalFilesDir(null), "shots");
        folder.mkdirs();
        return folder;
    }

    private void shot(String name) {
        tv.takeScreenshot(new File(folder(), name + ".png"));
    }
}
