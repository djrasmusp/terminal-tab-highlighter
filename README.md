# Terminal Tab Color (prototype 2)

Farver terminal-tabs i JetBrains IDE'er: manuelt med højreklik, og automatisk efter den kommando, der kører.

**Status: skrevet, men ikke kompileret eller afprøvet.** Arbejdsmiljøet, koden er skrevet i, kunne ikke nå
JetBrains' og Gradles servere. Første kørsel kan derfor give en lille kompileringsfejl, som er hurtig at rette.

## Byg

Kræver JDK 21. Åbn mappen i IntelliJ IDEA (Gradle-sync sker automatisk), eller kør i en terminal:

    gradle buildPlugin        # hvis du har Gradle installeret (brew install gradle)

Pluginet ligger bagefter i `build/distributions/terminal-tab-color-0.1.0.zip`.
Vil du prøve det i en afskærmet IDE først: `gradle runIde`.

Giver bygget fejl om `com.intellij.terminal.frontend...` (ukendte klasser), så tilføj i `build.gradle.kts`
under `intellijPlatform { ... }` en linje `bundledModule("intellij.terminal.frontend")`.
Giver `ColorChooser.chooseColor` en fejl, står der en reserve i en kommentar i `SetTerminalTabColorAction.kt`.

## Installér

Settings > Plugins > tandhjulet > Install Plugin from Disk… > vælg zip-filen. Genstart IDE'en.

## Automatisk farve efter kommando

Standardregler: `opencode` = grøn, `claude` = orange.

- Fanen får farven, mens kommandoen kører, og går tilbage til den manuelle farve (eller ingen), når kommandoen slutter.
- Regler redigeres under Tools > Edit Terminal Tab Color Rules… En regel pr. linje: `kommando=#RRGGBB`.
- Kommandoen genkendes på sit første ord (også efter `&&`, `;` og `|`). `FOO=1`, `sudo`, `env`, `time` osv. springes over.
- Kræver, at terminalens shell integration virker. Det gør den kun for Bash, Zsh og PowerShell
  (og ikke for Zsh med Powerlevel10k). Bruger du en anden shell, virker kun den manuelle farve.
- Bruger terminal-API'et fra 2025.3, som JetBrains kalder eksperimentelt. Er det ændret i din version,
  slår pluginet kun den automatiske del fra (der står en advarsel i `idea.log`), og manuel farve virker stadig.

## Manuel farve

1. Højreklik en tab. Findes "Set Terminal Tab Color…" der, så vælg en farve.
   Ellers: Tools > Set Terminal Tab Color… (virker på den valgte tab), eller Find Action (Cmd/Ctrl+Shift+A).
2. Prototypen sætter BÅDE den indbyggede `tabColor` og en farvet prik som ikon:
   - ser du en farvet fane, virker `tabColor`, og ikonet kan fjernes
   - ser du kun prikken, tegner terminalen ikke `tabColor`, og prikken er løsningen
3. Luk og åbn projektet igen. Den manuelle farve bør være tilbage (IDE'en gemmer den selv i `.idea/workspace.xml`).

## Kendte begrænsninger

- Den manuelle farve er knyttet til tabbens navn. Omdøbes en tab, følger farven med. Har to tabs samme navn, deler de farve.
- Menuplaceringen er fundet ved at lede efter den gruppe, der indeholder terminalens "Rename"-handling.
  Resultatet står i `idea.log` (søg på `TerminalTabColor`).
- Regler er fælles for alle projekter. Manuelle farver gemmes pr. projekt.
