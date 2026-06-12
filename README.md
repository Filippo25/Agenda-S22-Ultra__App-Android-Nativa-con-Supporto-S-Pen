# Agenda S22 Ultra — Daily Planner Nativo per Android

**Agenda S22 Ultra** è un'applicazione Android nativa sviluppata per massimizzare la produttività, con un'ottimizzazione specifica per l'uso della S Pen. Progettata seguendo rigorosamente la filosofia "local-first", l'app non richiede account o connessioni esterne: ogni dato rimane esclusivamente e in modo sicuro sul tuo dispositivo.

## ✨ Funzionalità Principali

* **Interfaccia Jetpack Compose:** UI completamente reattiva, tondeggiante e moderna (ispirata agli standard di design più puliti), realizzata senza l'uso di layout XML.
* **Integrazione S Pen Assoluta:** Un overlay su tela trasparente ti permette di prendere appunti a mano libera ovunque sullo schermo. Include il *palm rejection* (ignora il tocco delle dita) e salva le coordinate in modo assoluto.
* **Gestione Impegni Avanzata:** Organizza le tue giornate con task e sotto-impegni. Personalizza la grandezza del testo, assegna codici colore (Base, Blu, Rosso) e aggiungi tag emoji per riconoscere a colpo d'occhio le tue attività.
* **Sistema di Promemoria:** Imposta notifiche push locali tramite un comodo tastierino modale, programmando avvisi esatti prima dell'evento (es. 5, 15 o 30 minuti prima).
* **Widget Glance per la Home:** Tieni sempre sotto controllo le attività del giorno corrente direttamente dalla schermata home, con aggiornamenti in tempo reale sul completamento dei task.
* **Tema Dinamico:** Supporto nativo per la modalità chiara e scura basato sulle impostazioni di sistema, gestito tramite Material 3.

## 🛠️ Stack Tecnologico

* **Linguaggio Principale:** Kotlin
* **UI Framework:** Jetpack Compose, Material 3
* **Architettura Software:** MVVM con Repository Pattern
* **Gestione Dipendenze:** Hilt (Dagger)
* **Database Locale:** Room (SQLite)
* **Notifiche e Background:** AlarmManager, BroadcastReceiver
* **Integrazione Widget:** Jetpack Glance
