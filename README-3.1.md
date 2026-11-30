# PricePulse 3.1.1 — surse actualizate, build de verificat

Proiect bazat pe 3.1 Preview, nu o rescriere clean-room. Păstrează applicationId `com.adrian.pricepulse` și corecția MiniPulse fără LocalLifecycleOwner. Logo-ul intro are marginile transparente decupate și spațiu de 2 dp. Include migrarea Room 4→5, căutare de oferte prin rezultate web HTML și magazine cunoscute, evaluarea potrivirilor, scoruri de încredere, filtre, verificare adaptivă, analiză de istoric, gesturi grafic, preț țintă și autentificare biometrică Android 11+ (metoda de securitate a telefonului pe versiunile mai vechi). Fără servicii de conversie valutară sau calcul transport.

## Limitări și verificări necesare
- Build-ul local nu a pornit: Gradle 8.7 nu a putut fi descărcat (UnknownHostException). Compilarea, testele Android, migrarea pe date reale și instalarea nu sunt confirmate.
- Descoperirea prin rezultate HTML DuckDuckGo este best-effort; poate fi blocată sau incompletă. Nu garantează acoperirea tuturor magazinelor sau identificarea tuturor variantelor.
- Traducerea integrală a tuturor textelor și alertelor, toate criteriile de notificare, confirmarea manuală a prețurilor și învățarea regulilor, toate criteriile din specificația extinsă și formatul tuturor valutelor necesită audit suplimentar. Valorile sunt încă stocate pe scară de 100 unități per unitate monetară; nu sunt convertite între monede.
- Migrarea 4→5 este nedistructivă prin SQL; schema și semnătura APK trebuie verificate. Versiunile vechi ale bazei 1–2 aveau fallback distructiv în proiectul inițial.
- Testele unitare existente sunt păstrate, iar testele noi verifică economiile între monede, analiza, programarea adaptivă și respingerea unei variante diferite. Nu au fost rulate prin Gradle.

## GitHub
Workflow inclus: `.github/workflows/build-apk.yml`. Dacă îl creezi manual în GitHub, folosește un singur workflow pentru același build. Acesta rulează `testDebugUnitTest assembleDebug`. Instalează peste versiunea actuală numai dacă semnătura este aceeași; nu dezinstala pentru a rezolva o eroare de instalare. Fă backup înainte de testare dacă este posibil.
