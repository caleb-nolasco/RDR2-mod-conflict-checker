# RDR2 Conflict Checker
 
A small Java command-line tool that scans your Red Dead Redemption 2 `lml` mod folder to find possible conflicts.
 
## The Problem
 
RDR2 mods installed through lml (Lenny's Mod Loader) are just folders full of game files. When two mods contain a file with the same name, one can silently overwrite or clash with the other, and the result is crashes or missing features. The aim of this project is to automatically check for conflicts, and allow the user to save a report log and/or flag a false-positive.
 
## How It Works
 
1. The tool looks for an `lml` folder in the directory it is run from and walks every file inside it.
2. Files that are never real conflicts are skipped: `install.xml`, `desktop.ini`, and anything in lml's special `stream` and `replace` folders.
3. Every remaining file is grouped by its file name. Any name that shows up in two or more places is reported as a conflict.
4. The `replace` folder gets its own check: if a file inside `replace` shares a name with a file outside it, a "potential conflict" warning is added to the report.
5. `ignored-conflicts.txt` (if it exists) loads at the start and leaves any names on that list out of the report. After the report prints, you can enter the numbers of conflicts you want to ignore, and those names are added to the file for next time.
6. You can choose to save the whole report to a timestamped log file.
![System diagram](docs/system-diagram.svg)
 
## Tech Stack
 
- **Language:** Java (JDK 25 or newer)
- **Libraries:** Java standard library only. No external dependencies.
- **External tools:** Windows batch files (`build.bat`, `run.bat`) to build and launch the program.
- **Data storage:** plain text files, no database.
  - `ignored-conflicts.txt` holds the ignore list.
  - `report-log-<timestamp>.txt` holds saved reports.
## Repo Layout
 
```
<repo-name>/
├── README.md                 <- you are here
├── build.bat                 <- compiles the code and creates ConflictFinder.jar
├── run.bat                   <- launches ConflictFinder.jar
├── docs/
│   └── system-diagram.svg    <- the diagram above
└── src/
    └── ConflictFinder.java   <- the program
```
 
After you build, two more things appear: an `out/` folder (compiled classes) and `ConflictFinder.jar` (the runnable program).
 
## Setup and Running (Windows)
 
Follow these steps in order. Each step says what you should see when it works.
 
### What you need
 
- Windows (the `.bat` files are Windows-only; see [Mac / Linux](#mac--linux) at the bottom for the manual commands)
- Git, to clone the repo (or download the repo as a ZIP from GitHub instead)
- JDK 25 or newer (installed in Step 1)
### Step 1: Install Java (JDK 25 or newer)
 
1. Download and install JDK 25 or newer.
2. Open a **new** Command Prompt (press the Windows key, type `cmd`, press Enter) and check both commands work:
```
java -version
javac -version
```
 
You should see a version number of 25 or higher for both.
 
### Step 2: Get the code
 
In Command Prompt, go to the folder where you want the project, then clone it and move into it:
 
```
git clone https://github.com/<your-username>/<repo-name>.git
cd <repo-name>
```
 
(If you downloaded the ZIP instead, unzip it and `cd` into the unzipped folder.)
 
### Step 3: Build the program
 
Double-click **`build.bat`** in the repo folder, or run it from the Command Prompt:
 
```
build.bat
```
 
You should see:
 
```
Built ConflictFinder.jar
Press any key to continue . . .
```
 
Press any key to close it. Two new items now exist in the repo folder: the `out` folder and **`ConflictFinder.jar`**. You only need to build once.
 
### Step 4: Put the program next to an `lml` folder
 
The tool only scans a folder named `lml` that sits **in the same folder as the program**. Pick one of these two options.
 
**Option A: Your real RDR2 install**
 
Copy **`ConflictFinder.jar`** and **`run.bat`** into the folder that contains your `lml` folder (your RDR2 game folder). Then go to Step 5.
 
**Option B: A quick test with fake mods (no game needed)**
 
From the repo folder in Command Prompt, run these commands one at a time. They make a `test` folder holding a fake `lml` folder with two "mods" that both contain a file called `weapons.ymt`, then copy the program into it:
 
```
mkdir test\lml\ModA test\lml\ModB
echo a> test\lml\ModA\weapons.ymt
echo b> test\lml\ModB\weapons.ymt
copy ConflictFinder.jar test\
copy run.bat test\
```
 
Then go to Step 5, using the `test` folder.
 
### Step 5: Run it
 
Double-click **`run.bat`** (the copy that is next to your `lml` folder), or from Command Prompt:
 
```
cd test
run.bat
```
 
(Skip the `cd test` if you are in your RDR2 folder instead.) `run.bat` always switches to its own folder before starting, so it scans the `lml` folder right next to it no matter how you launch it.
 
### Step 6: Use the tool
 
The tool prints the conflicts it found, then asks two questions:
 
1. **`Enter numbers to ignore (e.g. 1,3), or press ENTER to skip:`**
   Type the number(s) of any conflicts that are not real, separated by commas, then press Enter. Those file names are saved to `ignored-conflicts.txt` and will not be reported again. Press Enter with nothing typed to skip.
2. **`Create report log? (y/n):`**
   Type `y` to save the report as `report-log-<date>_<time>.txt` in the same folder as the jar. Type `n` to skip.
Press Enter one last time to exit.
 
### Example run
 
Paths below are shortened examples. Your report will show the full path to each file.
 
```
The following files have conflicts:
[1] weapons.ymt
	C:\Games\RDR2\lml\Better Guns\weapons.ymt
	C:\Games\RDR2\lml\Realistic Ballistics\weapons.ymt
[2] shared_config.meta
	C:\Games\RDR2\lml\Horse Pack\shared_config.meta
	C:\Games\RDR2\lml\Saddle Pack\shared_config.meta
Potential conflict with file ped.ymt in replace folder:
	C:\Games\RDR2\lml\replace\ped.ymt
	C:\Games\RDR2\lml\Outfit Pack\ped.ymt
 
Enter numbers to ignore (e.g. 1,3), or press ENTER to skip: 2
Added 1 file(s) to ignore list.
 
Create report log? (y/n): y
Report saved to: C:\Games\RDR2\report-log-2026-11-29_14-05-31.txt
 
Press Enter to exit...
```
 
On the next run, `shared_config.meta` no longer appears because it is on the ignore list. To un-ignore a file, open `ignored-conflicts.txt` and delete its line.
 
With the Option B test folder, you should see one conflict (`weapons.ymt`) listing the `ModA` and `ModB` copies.
 
If no conflicts exist, the output is simply:
 
```
No conflicts found.
 
Press Enter to exit...
```
 
## What the Batch Files Do
 
**`build.bat`** compiles `src/ConflictFinder.java` into the `out` folder and packages it as `ConflictFinder.jar`:
 
**`run.bat`** switches to the folder it lives in (`%~dp0`) and starts the jar, so the tool always scans the `lml` folder next to it:
 
## Mac / Linux
 
The `.bat` files only work on Windows. On Mac or Linux, build and run manually from the repo folder:
 
```
mkdir -p out
javac -d out src/ConflictFinder.java
jar --create --file ConflictFinder.jar --main-class ConflictFinder -C out .
```
 
Then put the jar next to an `lml` folder (or make a test one) and run it from that folder:
 
```
mkdir -p test/lml/ModA test/lml/ModB
echo a > test/lml/ModA/weapons.ymt
echo b > test/lml/ModB/weapons.ymt
cp ConflictFinder.jar test/
cd test
java -jar ConflictFinder.jar
```
 
## Roadmap
 
Planned with an Eisenhower matrix (important vs. urgent).
 
**Do (MVP)**
- [x] Loop through the folders inside `LML`
- [x] Recursive file searching to find same-named files
- [x] Conflict report text output (console, with an optional saved log file)
**Delegate (use a library)**
- [x] Use Java's built-in `java.nio.file` for scanning and file handling instead of external libraries
**Schedule (V2.0+)**
- [x] Let the user hide certain conflicts so the program skips them (done early with `ignored-conflicts.txt`)
- [ ] Track whether files are truly duplicates (compare contents, not just names)
- [ ] Support multiple games
**Cut from scope:** syncing conflict reports, Nexus Mods API endpoints, and launching the program from inside the game.
 
Video walkthrough: _link coming soon_
 

<p align="center"><img width="850" height="1100" alt="System diagram" src="https://github.com/user-attachments/assets/d5cd0815-b785-41d1-9ae2-f7f0d7409512" /></p>

<p align="center"><img width="483" height="628" alt="Example run" src="https://github.com/user-attachments/assets/ad510981-3afc-48cf-8e88-bf2758f625ac" /></p>

