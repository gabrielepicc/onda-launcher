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

## Da fare (servono gli screenshot del telefono o una decisione)

- **Home densa come Niagara**: interlinea e dimensione delle icone dei preferiti da tarare sul telefono (oggi 44 dp × scala).
- **Popup**: valutare di togliere il sottotitolo «Apri l'app» (l'intera intestazione è già toccabile) e di mostrare l'ora dell'ultima notifica nell'intestazione.
- **Impostazioni**: `SettingsScreen.kt` supera le 1600 righe; va diviso per pagina (regola del progetto) prima della prossima passata grafica.
- **Contrasto automatico**: misurare la luminosità dello sfondo e regolare il velo di home e ricerca invece di un valore fisso.
- **Verifica a scala carattere 1,3** di tutte le schermate con screenshot.
