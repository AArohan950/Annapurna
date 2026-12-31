package com.example.annapurna;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.ContextThemeWrapper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Screenshot + accessibility regression harness using the existing
 * Robolectric stack (no new dependencies). Renders the About screen with
 * native graphics in English, Hindi, and an RTL locale, writes PNGs to
 * build/screenshot-accessibility/ for CI artifact review, and asserts the
 * rendered hierarchy stays labelled, laid out, and non-blank. Promote a
 * reviewed PNG to a golden image before enabling pixel-diff assertions.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 35)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class ScreenshotAccessibilityTest {

    @Test
    public void englishRendersLabelledScreenshot() throws Exception {
        render("en", Locale.ENGLISH, View.LAYOUT_DIRECTION_LTR, 1.0f);
    }

    @Test
    public void hindiRendersLabelledScreenshot() throws Exception {
        Context hindi = render("hi", new Locale("hi"), View.LAYOUT_DIRECTION_LTR, 1.0f);
        Context english = localizedContext(Locale.ENGLISH, 1.0f);
        assertNotEquals("Hindi title should be translated",
                english.getString(R.string.title_about),
                hindi.getString(R.string.title_about));
    }

    @Test
    public void rtlRendersLabelledScreenshot() throws Exception {
        // No values-ar resources yet: strings fall back, but layout direction
        // must mirror so RTL regressions surface before translations land.
        render("ar-rtl", new Locale("ar"), View.LAYOUT_DIRECTION_RTL, 1.0f);
    }

    @Test
    public void largeTextEnglishStillRenders() throws Exception {
        render("en-large-text", Locale.ENGLISH, View.LAYOUT_DIRECTION_LTR, 1.3f);
    }

    private Context localizedContext(Locale locale, float fontScale) {
        Context base = RuntimeEnvironment.getApplication();
        Configuration config = new Configuration(base.getResources().getConfiguration());
        config.setLocale(locale);
        config.setLayoutDirection(locale);
        config.fontScale = fontScale;
        return new ContextThemeWrapper(
                base.createConfigurationContext(config), R.style.Theme_Annapurna);
    }

    @Test
    public void homeScreenEnglishLightRenders() throws Exception {
        // Home content (chips, recipes) is populated at runtime, so this
        // asserts the static shell renders non-blank with its search and
        // category filter row; the label scan covers the About screen.
        View root = renderLayout(R.layout.activity_main, "home-en-light",
                Locale.ENGLISH, View.LAYOUT_DIRECTION_LTR, 1f, false);
        assertNotNull(root.findViewById(R.id.cardSearch));
        assertNotNull(root.findViewById(R.id.chipGroupCategories));
        assertEquals(View.VISIBLE,
                root.findViewById(R.id.chipGroupCategories).getVisibility());
    }

    private Context render(String tag, Locale locale, int direction, float fontScale)
            throws Exception {
        return renderLayout(R.layout.activity_about, "about-" + tag, locale,
                direction, fontScale, true).getContext();
    }

    private View renderLayout(int layout, String tag, Locale locale, int direction,
            float fontScale, boolean checkLabels) throws Exception {
        Context context = localizedContext(locale, fontScale);
        View root = LayoutInflater.from(context)
                .inflate(layout, null, false);
        root.setLayoutDirection(direction);
        int width = View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY);
        int height = View.MeasureSpec.makeMeasureSpec(1920, View.MeasureSpec.EXACTLY);
        root.measure(width, height);
        root.layout(0, 0, root.getMeasuredWidth(), root.getMeasuredHeight());
        assertEquals(direction, root.getLayoutDirection());
        assertEquals(1080, root.getWidth());
        assertEquals(1920, root.getHeight());

        Bitmap bitmap = Bitmap.createBitmap(1080, 1920, Bitmap.Config.ARGB_8888);
        root.draw(new Canvas(bitmap));
        Set<Integer> colours = new HashSet<>();
        for (int y = 0; y < bitmap.getHeight(); y += 16) {
            for (int x = 0; x < bitmap.getWidth(); x += 16) {
                colours.add(bitmap.getPixel(x, y));
            }
        }
        assertTrue(tag + " screenshot looks blank: " + colours.size() + " colours",
                colours.size() > 8);

        File dir = new File("build/screenshot-accessibility");
        assertTrue(dir.mkdirs() || dir.isDirectory());
        File png = new File(dir, tag + ".png");
        try (FileOutputStream out = new FileOutputStream(png)) {
            assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, out));
        }
        assertTrue(png.getPath() + " was not written", png.length() > 0);

        List<String> texts = new ArrayList<>();
        List<String> unlabelled = new ArrayList<>();
        collect(root, texts, unlabelled);
        assertFalse(tag + " rendered no text", texts.isEmpty());
        assertTrue(tag + " has unlabelled clickable views: " + unlabelled,
                !checkLabels || unlabelled.isEmpty());
        return root;
    }

    private void collect(View view, List<String> texts, List<String> unlabelled) {
        if (view.getVisibility() != View.VISIBLE) {
            return;
        }
        CharSequence label = view.getContentDescription();
        if (view instanceof TextView) {
            CharSequence text = ((TextView) view).getText();
            if (text != null && text.toString().trim().length() > 0) {
                texts.add(text.toString());
                if (label == null) {
                    label = text;
                }
            }
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            if (label == null || label.toString().trim().isEmpty()) {
                label = findTextInViewGroup(group);
            }
            for (int i = 0; i < group.getChildCount(); i++) {
                collect(group.getChildAt(i), texts, unlabelled);
            }
        }
        if (view.isClickable() && view.isFocusable()
                && !(view instanceof ViewGroup)
                && (label == null || label.toString().trim().isEmpty())) {
            unlabelled.add(view.getClass().getSimpleName() + " id=" + view.getId());
        }
    }

    private CharSequence findTextInViewGroup(ViewGroup group) {
        for (int i = 0; i < group.getChildCount(); i++) {
            View child = group.getChildAt(i);
            if (child.getContentDescription() != null && !child.getContentDescription().toString().trim().isEmpty()) {
                return child.getContentDescription();
            }
            if (child instanceof TextView) {
                CharSequence t = ((TextView) child).getText();
                if (t != null && !t.toString().trim().isEmpty()) {
                    return t;
                }
            }
            if (child instanceof ViewGroup) {
                CharSequence t = findTextInViewGroup((ViewGroup) child);
                if (t != null && !t.toString().trim().isEmpty()) {
                    return t;
                }
            }
        }
        return null;
    }
}
