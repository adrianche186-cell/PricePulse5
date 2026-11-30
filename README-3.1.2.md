# PricePulse 3.1.2 — actualizare UI și funcționalitate

Proiect complet ca structură, bazat pe sursele arhivei 3.1.1 pentru a păstra schema Room, applicationId și funcționalitățile existente. Nu este o rescriere clean-room. Version code 6, version name 3.1.2. Schema Room rămâne 5.

## Modificări din această versiune
- Antet fix la derulare, Mini EKG în poziția existentă, intro cu marginile logo-ului decupate mai strâns.
- Carduri compacte, imagine 66 dp, preț și scor de încredere alăturate, deschidere și comparare pe un rând, verificare adaptivă în meniul produsului.
- Căutare și filtre compacte, culori Material3 întunecate și turcoaz, text și săgeți vizibile.
- Setări centralizate, selector RO/ENG cu radio, stare biometrică, comutator pentru toate notificările, acces la setările Android, export CSV, import linkuri, versiune.
- Traduceri extinse în sortare, istoric, notificări, mesaje și widget. Titlurile originale de produs nu se traduc. Detaliile erorilor provenite din biblioteci sau magazine pot rămâne în limba originală.
- Istoric cu un singur punct, perioadă selectată evidențiată, posibilitate de revenire dintr-o perioadă fără date, fără compararea valorilor din monede diferite.
- Imagini: preferă imaginea produsului principal din JSON-LD, exclude caruselele de recomandări; test unitar nou. Confirmare pentru adăugarea linkului distribuit. Verificarea prețului și scorului rămâne euristică, nu probabilitate calibrată.
- Păstrează comparatorul și verificarea adaptivă din 3.1.1 (intervale întregi în ore, nu 30 minute). Nu convertește valute și nu adaugă transport.

## Verificare și limitări
- Gradle nu a pornit local: `java.net.UnknownHostException: services.gradle.org`. Nu s-au rulat testele Gradle și nu s-a generat un APK în acest mediu. Workflow-ul rulează testDebugUnitTest și assembleDebug.
- Nu este validată migrarea pe telefon, aspectul la diverse dimensiuni de ecran, comportamentul exact al animațiilor, notificărilor și comparatorului în magazine reale. Procentul de reducere a înălțimii cardului este o țintă vizuală, nu o măsurătoare efectuată pe dispozitiv.
- Descoperirea ofertelor web este best-effort, fără garanția acoperirii tuturor magazinelor. Imaginile pot fi greșite dacă pagina însăși declară date greșite. Traducerile extinse nu constituie audit exhaustiv al tuturor mesajelor și bibliotecilor. Funcțiile avansate rămase din specificația inițială (de exemplu confirmarea și învățarea regulilor scraperului, alerte individuale complete și intervale de sub o oră) nu sunt declarate finalizate.
- Instalarea ca actualizare necesită aceeași semnătură APK. Nu dezinstala pentru a rezolva o eroare de instalare.

## GitHub
Extrage arhiva și încarcă fișierele și directoarele cu structura păstrată. În rădăcina repository-ului trebuie să existe `app/`, `gradle/` (inclusiv `gradle/wrapper/gradle-wrapper.jar`), `gradlew` și `.github/workflows/build-apk.yml`. Nu încărca doar fișierele din rădăcină. Workflow-ul este deja inclus.
