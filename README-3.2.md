# PricePulse 3.2.0 — Premium UI & UX

Proiect Android complet ca structură, bazat pe 3.1.2, nu rescriere clean-room. applicationId com.adrian.pricepulse, versionCode 7, schema Room 5 neschimbată.

## Nou în cod
- Header fix, mini EKG păstrat; acțiuni circulare cu contur, ripple, feedback haptic la refresh, rotație pe durata verificărilor RUNNING în WorkManager. Pull-to-refresh conectat la verificarea reală a produselor.
- Dashboard în două carduri, câmp link fără container exterior, adăugare cu plus, căutare rotunjită și pictogramă specifică filtrelor. Sortarea pe același rând cu valutele, inclusiv nume A–Z și preț în cadrul aceleiași monede.
- Carduri compacte, preț accentuat, butoane dreptunghiulare rotunjite cu pictograme, verificare adaptivă în meniul produsului. Sparkline din maximum 24 puncte reale din istoricul recent (30 zile la inițializarea ViewModel), doar aceeași monedă și minimum două puncte; culoare după variația netă. Nu inventează date.
- Logo intro fără spațiu suplimentar, glow stratificat, iconițe adaptive și legacy recentrate la toate densitățile. Mărirea iconiței adaptive limitată de zona de siguranță Android; imaginea a fost ușor redusă pentru a evita decuparea, nu mărită 10%.
- Setări cu pictograme, indicator RO/EN, temă AMOLED opțională persistentă; culori și forme Material3 rafinate. Comparație cu buton pe lățimea ecranului și spațiere redusă. Păstrează graficul interactiv și primul punct, comparatorul, notificările, biometria, import/export și scraperul din 3.1.2.
- Fără conversie valutară, fără transport. Reverificarea variațiilor mari și ținta adaptivă nu mai compară monede diferite.

## Verificări și limite
Gradle a eșuat înainte de compilarea Kotlin: UnknownHostException services.gradle.org. Nu există APK nou verificat. Testele unitare Gradle și instrumentate nu au rulat. Au trecut patru verificări Kotlin independente pentru normalizarea sparkline și parsarea XML. Aspectul, gesturile, autentificarea, migrarea și comportamentul pe telefon trebuie testate. Nu se declară implementate complet toate funcțiile avansate din planul anterior: localizarea nu a fost auditată exhaustiv; comparatorul rămâne best-effort; regulile de notificare individuale și confirmarea/învățarea scraperului nu au fost completate; intervalele adaptive rămân în ore întregi. Animații suplimentare de tranziție între ecrane și loading progresiv nu au fost adăugate. Nu se garantează acoperirea tuturor magazinelor.

## GitHub
Încarcă întreaga structură dezarhivată în repository, inclusiv app/, gradle/, gradlew și .github/workflows/build-apk.yml. Workflow-ul rulează testDebugUnitTest assembleDebug. Nu dezinstala aplicația actuală; semnătura APK trebuie să fie aceeași pentru actualizare. Nu șterge datele aplicației.
