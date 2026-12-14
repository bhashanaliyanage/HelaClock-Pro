package lk.sanoj.helaclok.pro.HelaClockPro;

import android.content.Context;
import android.graphics.Typeface;

final class SinhalaFonts {
    static final String PREF = "sinhala_font";
    static final class Entry {
        final String id, label, path;
        Entry(String id, String label, String path) { this.id = id; this.label = label; this.path = path; }
    }
    static final Entry[] ALL = {
        new Entry("emanee", "Emanee", "emanee.ttf"),
        new Entry("UN-Abhaya-regular-ru", "Abhaya Regular (experimental)", "sinhala_fonts/UN-Abhaya-regular-ru.ttf"),
        new Entry("UN-Abhaya-bold-2019-4-110", "Abhaya Bold", "sinhala_fonts/UN-Abhaya-bold-2019-4-110.ttf"),
        new Entry("UN-Alakamanda-4-95", "Alakamanda", "sinhala_fonts/UN-Alakamanda-4-95.ttf"),
        new Entry("UN-Arundathee", "Arundathee", "sinhala_fonts/UN-Arundathee.ttf"),
        new Entry("UN-Davasa", "Davasa", "sinhala_fonts/UN-Davasa.ttf"),
        new Entry("UN-Disapamok", "Disapamok", "sinhala_fonts/UN-Disapamok.ttf"),
        new Entry("UN-Gurulugomi", "Gurulugomi", "sinhala_fonts/UN-Gurulugomi.ttf"),
        new Entry("UN-Malithi-4", "Malithi", "sinhala_fonts/UN-Malithi-4.ttf"),
        new Entry("UN-Basuru-ru", "Basuru (experimental)", "sinhala_fonts/UN-Basuru-ru.ttf"),
        new Entry("UN-Bindumathi-ru", "Bindumathi (experimental)", "sinhala_fonts/UN-Bindumathi-ru.ttf"),
        new Entry("UN-Derana-ru", "Derana (experimental)", "sinhala_fonts/UN-Derana-ru.ttf"),
        new Entry("UN-Dharanee-ru", "Dharanee (experimental)", "sinhala_fonts/UN-Dharanee-ru.ttf"),
        new Entry("UN-Ganganee-ru", "Ganganee (experimental)", "sinhala_fonts/UN-Ganganee-ru.ttf"),
        new Entry("UN-Gemunu-ru", "Gemunu (experimental)", "sinhala_fonts/UN-Gemunu-ru.ttf"),
        new Entry("UN-Imanee-ru", "Imanee (experimental)", "sinhala_fonts/UN-Imanee-ru.ttf"),
        new Entry("UN-Indeewaree-ru", "Indeewaree (experimental)", "sinhala_fonts/UN-Indeewaree-ru.ttf"),
        new Entry("UN-Isiwara-ru", "Isiwara (experimental)", "sinhala_fonts/UN-Isiwara-ru.ttf"),
        new Entry("UN-Rajantha-ru", "Rajantha (experimental)", "sinhala_fonts/UN-Rajantha-ru.ttf"),
        new Entry("UN-Rashmi-ru", "Rashmi (experimental)", "sinhala_fonts/UN-Rashmi-ru.ttf"),
        new Entry("UN-Samantha-ru", "Samantha (experimental)", "sinhala_fonts/UN-Samantha-ru.ttf"),
        new Entry("UN-Sandhyanee-ru", "Sandhyanee (experimental)", "sinhala_fonts/UN-Sandhyanee-ru.ttf")
    };
    static Entry find(String id) {
        for (Entry entry : ALL) if (entry.id.equals(id)) return entry;
        return ALL[0];
    }
    static String selected(Context context) {
        return find(context.getSharedPreferences("MyPrefsFile", Context.MODE_PRIVATE).getString(PREF, "emanee")).id;
    }
    static Typeface typeface(Context context, String id) {
        return Typeface.createFromAsset(context.getAssets(), find(id).path);
    }
}
