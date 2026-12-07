# Revisione UX/UI – dicembre 2026

Revisione critica di **home, elenco app, popup e impostazioni**: problemi visivi, incoerenze e scelte che non seguono le
linee guida (Material 3, accessibilità WCAG 2.2, target ≥ 48 dp, niente testo troncato). Il riferimento per i
*comportamenti* è Niagara Launcher; grafica, icone e codice di Niagara non si copiano (regola del progetto).

Metodo: lettura del codice delle quattro aree e degli screenshot mandati dal telefono (realme GT 8 Pro). Non c'è un
emulatore in questo ambiente, quindi il «prima/dopo» è descritto, non fotografato: gli screenshot del dopo vanno fatti
sul telefono.

Legenda gravità: 🔴 si vede rotto · 🟠 rende l'uso più difficile · 🟡 incoerenza o rifinitura.

## Home

| # | Gravità | Prima | Dopo | PR |
|---|---|---|---|---|
| H1 | 🔴 | Con un widget accanto all'orologio la riga «data · batteria» si stringeva: «55%» finiva una cifra per riga e il «·» restava da solo sopra il widget. | Data, batteria e meteo vanno a capo **interi** (FlowRow, niente a capo dentro le parole). | #121 |
| H2 | 🔴 | Toccando un'icona vicino al bordo sinistro partiva spesso l'alfabeto: la zona invisibile sul lato opposto era larga 48 dp, le icone iniziano a 28 dp. | Sul lato opposto resta solo una striscia fissa di 14 dp sul bordo; si regola solo la zona del lato delle lettere. | #121 |
| H3 | 🟠 | Il tocco sulla notifica sotto un'app apriva direttamente l'app: nessun modo di leggere, rispondere o archiviare. | Il tocco sulla notifica apre il **popup** dell'app; il tocco sull'icona apre l'app (come Niagara). | #121 |
| H4 | 🟡 | All'arrivo di una notifica il nome dell'app nei preferiti **saltava** da 24 a 16 sp nello stesso fotogramma. | Il passaggio è animato (250 ms, easing emphasized): il nome si rimpicciolisce senza saltare. | questa |
| H5 | 🟠 | Scorrendo lentamente un carosello di widget si apriva il menu (pressione lunga partita prima dello scorrimento). | Nei caroselli la pressione lunga aspetta il doppio: uno scorrimento lento non apre il menu. | #121 |

## Elenco app

| # | Gravità | Prima | Dopo | PR |
|---|---|---|---|---|
| L1 | 🟠 | Le lettere dell'elenco (A, B, C…) erano grigie senza ombra: su uno sfondo chiaro o molto dettagliato quasi sparivano. | Stessa ombra del testo della home: leggibili su qualunque sfondo. | questa |
| L2 | 🟡 | I contatti nell'elenco avevano un altro stile (bodyLarge, angoli scritti a mano, altezza variabile) rispetto alle app. | Stesso stile e stessa altezza minima (56 dp) delle righe delle app, angoli dal token di forma: un solo ritmo verticale. | questa |

## Ricerca

| # | Gravità | Prima | Dopo | PR |
|---|---|---|---|---|
| S1 | 🔴 | Il velo sotto la ricerca era al 28%: con uno sfondo chiaro (montagne innevate nello screenshot) il testo bianco scendeva sotto il contrasto minimo. | Velo al 60%: testo ≥ 4,5:1 anche sugli sfondi chiari; lo sfondo resta intuibile. | questa |
| S2 | 🟡 | Il suggerimento dei prefissi andava su due righe («… / per le / impostazioni»). | Testo più corto che sta su una riga: «= calcolo · @ contatti · / impostazioni». | questa |
| S3 | 🟠 | «Cercate spesso» proponeva app poco utili. | A campo vuoto le **ultime app installate**, come Niagara. | #122 |

## Popup dell'app

| # | Gravità | Prima | Dopo | PR |
|---|---|---|---|---|
| P1 | 🟡 | Il sottotitolo «Apri l'app» era in labelSmall (11 sp) grigio: sotto la soglia di leggibilità consigliata. | labelMedium (12 sp), come i sottotitoli delle altre intestazioni. | questa |
| P2 | 🟠 | Notifiche squadrate, azioni piatte dello stesso colore della scheda, su due righe. | Angoli morbidi e pulsanti tonali su una riga (già fatto a novembre). | #103, #104 |

## Impostazioni e menu

| # | Gravità | Prima | Dopo | PR |
|---|---|---|---|---|
| T1 | 🔴 | Le voci che portano altrove troncavano il titolo: «Swipe a destra sulla cart…», «Aggiungi widget alla cart…». | I titoli vanno a capo e si leggono interi (in tutte le impostazioni e i fogli). | questa |
| T2 | 🟡 | Il riflesso del tocco di interruttori e voci era rettangolare e usciva dagli angoli arrotondati della scheda. | Il riflesso segue gli angoli della riga (token medium). | questa |
| T3 | 🟠 | «Elimina cartella (le app restano in home)»: titolo lungo, in rosso su due righe, ripetuto per intero anche nel pulsante del dialogo. | Titolo «Elimina cartella», spiegazione sotto in grigio («Le app restano in home»), pulsante del dialogo «Elimina». | questa |
| T5 | 🔴 | Editor delle automazioni (e dei profili): la barra Elimina / Annulla / Salva usciva dal bordo in basso, si vedeva solo un pezzo di «Salva». La finestra del dialogo si adattava al contenuto ed era più alta dello spazio visibile. | Nuovo `FullScreenDialog`: la finestra occupa esattamente lo spazio tra barra di stato e barra di navigazione e si restringe con la tastiera; la barra delle azioni resta intera. | questa |
| T4 | 🟠 | Nel menu della cartella non si potevano aggiungere app né scorciatoie; i widget erano righe tutte uguali senza indicare l'app. | «Aggiungi app» (scelta multipla con ricerca), «Aggiungi una scorciatoia», × per togliere; ogni widget ha icona e nome della sua app; gruppi in ordine (Cartella → App e scorciatoie → Widget → Comportamento → Elimina). | #121 |

## Seconda passata (fatta)

| # | Area | Prima | Dopo |
|---|------|-------|------|
| D1 | Home | Righe dei preferiti con 10 dp sopra e sotto e 18 dp tra icona e nome: poche app in vista. | Impostazioni → Home → «Densità delle righe»: Ariosa (l'aspetto di prima), **Normale** (predefinita, 6 dp / 16 dp), Compatta (3 dp / 14 dp). La riga non scende mai sotto i 48 dp di tocco (`data/HomeDensity.kt` + test). |
| D2 | Popup | Sotto il nome dell'app «Apri l'app», ripetuto e senza informazione. | Tolto: l'intestazione resta toccabile e lo dice al lettore di schermo; al suo posto, solo se ci sono notifiche, «Ultima notifica: 2 min». |
| D3 | Notifiche | Azioni nell'ordine dell'app, tutte con lo stesso peso; «Rispondi» per ultimo e spesso tagliato fuori dalla riga. | «Rispondi» per primo, pieno col colore primario e con l'icona; le azioni dell'app (Segna come letto, Silenzia…) a contorno, più leggere. Vale per popup, home e pannello dell'app. |
| D4 | Impostazioni | `SettingsScreen.kt` di 1635 righe. | Diviso: pagine Stile, Orologio, Testo, Icone (`SettingsLookPages.kt`), pagina Home (`SettingsHomePage.kt`), elenco pagine, voci cercabili e righe di supporto (`SettingsHelpers.kt`). Il file principale scende a circa 1050 righe. |
| D5 | Contrasto | Velo della ricerca fisso (0,6) e velo della home solo quello scelto a mano. | Velo regolato sulla luminosità del colore principale dello sfondo (Android 8.1+): ricerca tra 0,4 e 0,75 a seconda di quanto lo sfondo somiglia al testo; la home alza il velo scelto (fino a 0,3) solo se lo sfondo ha lo stesso tono del testo (`util/ReadabilityVeil.kt` + test). Senza informazioni sullo sfondo resta il comportamento di prima. |
| D6 | Testo grande | Nessun modo di provare la scala 1,3 senza cambiare le impostazioni di sistema. | Misure di sviluppo (7 tocchi sulla versione) → «Prova testo grande (1,3×)»: tutta Onda si mostra come con il carattere di sistema ingrandito, per controllare ogni schermata sul telefono. |

## Da fare

- **Verifica a scala carattere 1,3** schermata per schermata con la nuova prova (D6) e screenshot: serve il telefono.
- Dividere anche le pagine Alfabeto, Gesti, Benessere e App di `SettingsScreen.kt` (usano gli stati dei selettori condivisi: vanno spostati con loro).
