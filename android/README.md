# יוצר תמונות AI מסונן — Android

פרויקט Android Studio ראשוני ב-Kotlin + Jetpack Compose, עם ממשק RTL בעברית, בדיקת רכיבים מקומית ושער סינון מסוג fail-closed.

## סטטוס אמיתי
**זה עדיין אינו מוצר AI מלא.** אין כרגע מודל יצירת תמונות, מנוע עריכה, מודל תרגום או pipeline מאומת של Mehadrin Lens בתוך הפרויקט. בהתאם לכך, פעולת היצירה נעולה וכל תמונה נחשבת לא מאושרת. אין כפתור שמדמה יצירה.

## בנייה
נדרש Android Studio עם JDK 17 ו-Android SDK 35. פתחו את תיקיית `android` ובצעו Sync ואז Build > Build APK(s).

## ארכיטקטורה
- `MainActivity.kt`: ממשק Compose בעברית וב-RTL.
- `ModelInventory.kt`: בדיקת קיום משאבים מקומיים.
- `FilterGate.kt`: שער סינון שנכשל באופן בטוח עד להטמעת מנוע מלא.
- אין הרשאת INTERNET במניפסט.

## מגבלות שטרם נפתרו
1. יש לקבל ולבדוק את קוד ה-preprocessing וה-postprocessing של Mehadrin Lens, רישיונות המודלים ותנאי ההפצה. קובצי ONNX/NPZ לבדם אינם pipeline שלם.
2. יש לבחור מנוע diffusion שמסוגל לרוץ על ARM64, להוסיף את כל רכיביו ולמדוד peak RSS/PSS במכשיר היעד.
3. יש להוסיף תרגום מקומי לעברית, Vision, image-to-image, inpainting ו-outpainting.
4. יש לבצע בדיקות סינון על סט בדיקה מורשה, בדיקות כשל, ובדיקות offline מלאות במכשיר Cubot KingKong Mini 4.

## בטיחות
הסינון חייב להיות fail-closed. אין להציג או לשמור תמונה לפני אישור מכל שלבי הסינון. אין להציג את היישום כמאובטח או כמאומת עד להשלמת בדיקות בפועל.
