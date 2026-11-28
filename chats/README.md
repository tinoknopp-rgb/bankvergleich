# Bankvergleich-App (Gehaltskonto-Vergleich)

Live-App (Claude Artifact): https://claude.ai/artifact/DS6Xdy2XoES5yt8djAE2o9
Stand: 27.11.2026 · App-Version 1.3

## Dateien
- `index.html` – komplette App (HTML/CSS/JS in einer Datei)
- `data.json` – Konditionen (Konten, Kreditkarten, Kredit, Marktzins). Die App lädt sie beim Öffnen und über „Jetzt nach Updates suchen“.

## Funktionen
- Gehaltskonten-Rangliste: 10 Online-Banken, live gerechnet auf Gehalt + Guthaben (Zinsen minus Gebühren), Filter Visa/ohne Mindestgeldeingang/Dispo, Urteil sehr gut/gut/schlecht, Detailblatt mit Anmelde-Link
- Kreditkarten: 14 Karten (Revolving/Charge/Debit), Gebühren, Ausland, Bargeld, Teilzahlungszins, Beantragen-Link
- Kredit: Ratenrechner, „Lohnt sich?“-Urteil gegen Marktschnitt, Zusage leicht/schwer pro Bank, Zinsen-Lexikon, Überweisungskosten, Haushaltsrechner (möglicher Kreditbetrag)
- Schufa: KI-Auswertung hochgeladener Auskunft (PDF/Fotos/Text), kostenlose Datenkopie (Art. 15) und kostenpflichtige BonitätsAuskunft verlinkt, Brief-Formular (Datenkopie oder Korrektur Art. 16)
- KI-Prüfung (Claude) auf Klick + automatischer KI-Kurzcheck beim Öffnen
- Ablauf-Check für Aktionen (Feld `bis` in data.json), Status-Leiste
- Menü, Update-Bereich mit Versionslog, Bewertungen (Sterne + Kommentar, Durchschnitt aller Nutzer)

## Entscheidungen
- Web-App als Claude Artifact; KI über die `sample`-Fähigkeit (Konto des Nutzers), Bewertungen über `db` (`ratings/<user-id>`, jeder schreibt nur seine eigene)
- Konditionen getrennt in `data.json`, damit Updates ohne neue App-Version gehen
- Schufa-Daten werden nur im Browser verarbeitet und nicht gespeichert
- Kredit-Zusage „leicht/schwer“ ist eine Einschätzung, keine Zusage
- Tägliche automatische Recherche als geplante Aufgabe vorgesehen (Einrichtung muss erlaubt werden)

## Offen
- Geplante tägliche Aktualisierung von data.json einrichten
- Optional: Vorschaubild (Share-Menü)

## Hochladen (cmd)
```
cd Pfad\zum\entpackten\Ordner
git init
git add .
git commit -m "Bankvergleich-App 1.3"
git branch -M main
git remote add origin https://github.com/tinoknopp-rgb/bankvergleich-app.git
git push -u origin main
```
Vorher auf github.com ein leeres Repo `bankvergleich-app` anlegen.

## Lokal starten (cmd)
```
cd Pfad\zum\Ordner
python -m http.server 8000
```
Dann http://localhost:8000 öffnen (KI und Bewertungen laufen nur in Claude).
