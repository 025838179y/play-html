# יוצר תמונות AI מסונן — Android

פרויקט Android Studio ב-Kotlin + Jetpack Compose, עם ממשק RTL בעברית, בדיקת רכיבים מקומית ושער סינון מסוג fail-closed.

## סטטוס אמיתי
**זה עדיין אינו מוצר AI מלא.** שולבה כעת ספריית ONNX Runtime Android כדי להתחיל להריץ מקומית את מודלי הסינון של מהדרין Lens. עדיין אין בפרויקט את קובצי המודלים עצמם, את קוד ה-preprocessing/postprocessing או את כללי ההחלטה המקוריים. גם מודל יצירת התמונות ומנוע היצירה אינם משולבים. בהתאם לכך, פעולת היצירה נשארת נעולה וכל תמונה נחשבת לא מאושרת.

## מה אומת מתוך הפרסום במתמחים טופ
בפוסט על גרסאות קודמות תואר זוג מודלים:
- `det_500m.onnx` — SCRFD לאיתור פנים.
- `genderage.onnx` — סיווג גיל/מגדר משוער.

בעדכון לגרסה 6.0.0 מוזכרים FairFace ו-YuNet, אך הפרסום שנבדק אינו מספק שמות קבצים מדויקים, גרסאות, tensor shapes או את כל פרטי ה-preprocessing/postprocessing. לכן לא ננחש את הממשק שלהם ולא נכריז שהם משולבים.

## מה נוסף בבנייה הנוכחית
- תלות `com.microsoft.onnxruntime:onnxruntime-android:1.22.0` להרצת ONNX מקומית ב-Android.
- `MehadrinLensOnnxRuntime.kt`: רכיב בדיקה שטוען קובץ ONNX דרך ONNX Runtime ומדווח על שמות הקלטים והפלטים שלו. זה מאמת טעינה מבנית בלבד — לא מבצע סיווג תמונה ולא מחליף את pipeline הסינון.
- `ModelInventory.kt`: מציג במפורש את שני שמות המודלים שתוארו בפרסום, ומבדיל ביניהם לבין זוג FairFace + YuNet של גרסה 6.
- `model-pack.example.json`: עודכן כך שחבילת מודלים לדוגמה תדרוש את שני קובצי ONNX יחד עם קובצי preprocessing/postprocessing ו-manifest.
- שער הסינון נשאר fail-closed: שום תמונה לא תוצג לפני שכל שלבי הסינון המקוריים הוטמעו ונבדקו.

## בנייה
נדרש Android Studio עם JDK 17 ו-Android SDK 35. פתחו את תיקיית `android` ובצעו Sync ואז Build > Build APK(s).

## ארכיטקטורה
- `MainActivity.kt`: ממשק Compose בעברית וב-RTL.
- `ModelInventory.kt`: בדיקת רכיבים מקומיים.
- `MehadrinLensOnnxRuntime.kt`: טעינת ONNX ובדיקת ממשק קלט/פלט.
- `LocalModelPackRepository.kt`: בחירת תיקיית מודלים מקומית דרך Android Storage Access Framework, שמירת הרשאת קריאה ובדיקת manifest וקבצים נדרשים עד 20 GiB (בדיקה מבנית בלבד).
- `native/build-sdcpp-android-arm64.sh`: סקריפט בנייה למועמד מנוע CPU של stable-diffusion.cpp עבור ARM64.
- `DeviceCompatibility.kt`: אבחון מקומי של ABI, זיכרון פיזי, מחלקת הזיכרון לאפליקציה ופרטי המכשיר.
- `FilterGate.kt`: שער סינון שנכשל באופן בטוח עד להטמעת מנוע מלא.
- `OfflineGenerationPipeline.kt`: חוזים למנוע תרגום, מנוע יצירה ומסנן; התמונה מוחזרת רק לאחר אישור מפורש.
- `GenerationMemoryPolicy.kt`: בקרת קבלה למודלים עם תקרת זיכרון AI של 2.5GiB ושמירת 384MiB למערכת.

## חבילת מודלים מקומית
התיקייה צריכה להכיל `model-pack.json` לפי הדוגמה `model-pack.example.json`, וכן את כל הנתיבים שמופיעים ב-`required_files`. בדוגמה הנוכחית נדרשים:
- `generator/model.gguf`
- `safety/manifest.json`
- `safety/preprocess.json`
- `safety/postprocess.json`
- `safety/det_500m.onnx`
- `safety/genderage.onnx`

הבדיקה בודקת רק שקובץ ה-manifest תקין ושקבצים קיימים ואינם ריקים. היא אינה מאמתת רישיון, תקינות ONNX, התאמת preprocessing/postprocessing או איכות/בטיחות של תוצאות הסינון.

## מה עדיין חסר לפני הפעלה אמיתית
1. קובצי ONNX עצמם, עם רישיונות ותנאי הפצה מאומתים.
2. מימוש preprocessing מדויק של תמונה, זיהוי פנים, crop/alignment ופענוח פלט SCRFD.
3. מימוש GenderAge עם normalization, tensor shapes, thresholds וכללי החלטה תואמים למימוש המקורי.
4. פרטי המודלים החדשים FairFace + YuNet בגרסה 6, אם בוחרים בהם במקום הזוג הישן.
5. בדיקות השוואה מול תוצאות מהדרין Lens על סט בדיקה מורשה, כולל מצבי כשל; עד אז הסינון לא מאושר.
6. מנוע יצירת תמונות ARM64 משולב ומודל diffusion מתאים, וכן תרגום מקומי לעברית.
7. בדיקות ביצועים, זיכרון ופעולה offline מלאה במכשיר היעד.

## בטיחות
הסינון חייב להיות fail-closed. אין להציג או לשמור תמונה לפני אישור מכל שלבי הסינון. אין להציג את היישום כמאובטח או כמאומת עד להשלמת בדיקות בפועל.
