# ChemStrap
## Game design and development plan

ChemStrap is a single-player, top-down 2D chemistry game. The player manages a laboratory from above, solves experiments, automates successful processes, and runs a business. The visual direction is realistic illustrated 2D. Content mods are part of the first playable build.

The following mission, controls, technical choices, and milestones are proposals for playtesting.

## First mission — The cloudy shipment

A customer orders three clear blue batches. The starter stock contains water, suspended grit, and a fictional soluble blue dye. The player can inspect a sample, pour a test batch, filter it, and compare the result against the order. An ordinary particle filter catches the grit while dissolved dye passes through. The notebook shows where each component went and labels the fictional dye.

The first accepted sample saves the player's settings as a production preset. Place a feed tank, filter, and collection tank on the same floor, connect their ports, and apply the preset. A second order asks for a lighter shade. Adding water changes the concentration and the volume. The player must account for available tank space and the cost of a second delivery.

- The order panel shows remaining volume, acceptable dye concentration, clarity, payout, and estimated costs.
- The inspector shows component amounts, flow direction, capacity, and the reason a machine stopped.
- Failed batches can be reworked. A full tank pauses upstream transfer. No material silently disappears.
- The first mission ends when the customer accepts three batches and the ledger shows revenue, costs, and profit. The second order tests whether players can use the same equipment for a new specification.

## Modes

- Career starts with one bench and limited funds. Reinvest profits in floor space, instruments, and larger equipment.
- Sandbox opens the full catalog with optional costs and unlimited test supplies.
- Campaign uses authored scenarios with constraints, optional hints, and replayable objectives. The first scenario teaches separation. Later scenarios introduce concentration, phase changes, and recycling.

All modes use the same simulation and content definitions.

## Presentation and controls

Use illustrated overhead equipment with consistent light, contact shadows, visible tank levels, moving flow indicators, and distinct silhouettes. Keep labels readable at different zoom levels. Show quality with numbers and icons as well as color.

Pan with middle drag or WASD, zoom at the pointer with the wheel, click to inspect or place, R to rotate, and Escape to cancel. A build palette sits along the bottom. Selecting a machine opens a side inspector. A bench view allows manual experiments without leaving the floor. Support pause and time controls.

## Java project

- Target Java 17, Java2D and Swing. Entry point com.tndmadman.chemstrap.App.
- Match StarChem's Windows workflow. run-chemstrap.bat locates the JDK, compiles UTF-8 sources with javac --release 17, includes resources, launches the game, and keeps failures visible. Support paths with spaces and no installed Gradle.
- Provide Gradle run, check, and executable JAR tasks. Test both launch paths on Windows.
- Separate simulation, content loading, rendering, input, scenarios, economy, and persistence. Run the simulation at a fixed tick rate independently of rendering. Use stable IDs and explicit units.
- Use the same operations for manual and automated processing. Track material in vessels, lines, products, and collected waste. Record costs once per transaction.
- Save versioned local worlds with backup recovery, active mod versions, pending transfers, orders, and the ledger. Defer networking.

## Mods from the first build

Load the base game as a content pack. Start with UTF-8 properties files and PNG art so the direct compiler workflow needs no external libraries. Each pack declares an ID, version, content format, and dependencies. Use namespaced IDs for materials, equipment, processes, and scenarios. Mark fictional substances and distinguish educational notes from game rules.

Ship an example pack that adds a dye and a customer order without Java edits. Validate missing dependencies, duplicate IDs, invalid quantities, and broken references before play. Explain errors with the pack and file name. If a save needs a missing pack, preserve the save and list what to restore. Executable plugins are outside the initial scope.

## Milestones and acceptance tests

1. Build and content loader. A clean checkout launches from the batch file and Gradle. The example pack loads and a malformed pack produces an actionable error.
2. Interactive bench. The player separates grit from dye, inspects the result, and saves a preset. Tests verify component totals and dilution.
3. Production floor. Place, rotate, connect, and remove equipment. A full output pauses flow and resumes after space becomes available. Manual and automated batches give matching results.
4. Business and persistence. Complete the first order, receive payment once, save mid-transfer, and resume with identical balances and material totals.
5. Modes and art. Play the first campaign scenario, expand a career laboratory, and experiment in sandbox. Verify readability at common window sizes and zoom levels.
6. Release checks. Test Windows launch from a folder with spaces, packaged resources, missing mods, backup recovery, and a long automated production run.

## Open design decisions

- Should players build individual pipes and pumps or draw automatic connections between ports?
- Should the bench reveal exact composition immediately or require tests to identify unknown samples?
- Should career mode allow bankruptcy or offer recovery contracts?
