# ChemStrap

## Play the garage foundation (0.1)

Download and extract this branch or clone the repository. Install a JDK 17 or later with java and javac on PATH. On Windows, double-click **run-chemstrap.bat**. No Gradle installation is needed for this route. With Gradle installed, use `gradle run`, `gradle check` or `gradle jar`.

Choose **Campaign**. Click three empty floor tiles in order to place the feed tank, filter and receiver. Auto-link connects the stages. For manual connections, switch it off before placement and select each pair in Link ports mode. Press Start filtration, then Deliver batch. Complete three deliveries to finish. Career continues with dilution orders. Sandbox uses the same practice line without money limits.

- Press **L** or click **Lines** in the header to open the production manager. Select a line and choose Open, Add line, Buy room or New floor. The garage starts at 32 × 32. Choose each new room’s width and depth independently from 8 through 32 in four-tile increments. The provisional price is $1 per tile, including the first room on a new floor. Sandbox expansion is free.
- Choose a general laboratory, industrial production hall, chemical storage warehouse or research laboratory. Blue labs reduce batch costs, orange industrial halls accelerate production, yellow warehouses expand shared storage and purple research rooms boost research points (RP). Each includes a fixed equipment bonus. The floor arrows switch floors. Middle-drag horizontally through connected rooms or click a neighboring room to focus it. Equipment and pipe routing stay inside each room. Previous factory saves retain 32 × 32 rooms.
- Press **R** or click **Research**. Assign a placed idle filter to generate RP over simulated time. That line cannot produce until released. The room control toggle applies a simplified environmental bonus. Technologies require prerequisites, RP, money (except sandbox), and a correct chemistry answer. Wrong answers are free.
- Open **Research → Technology network** for 500 unlocks. Four foundation upgrades lead to 99 topics across nine disciplines, five ranks per topic, then Integrated laboratory. Drag, zoom with the wheel, switch orientation or filter by discipline. Search by title, ID or benefit. Enter advances to the next match. Select prerequisites on the right to navigate to them.
- Ranks I and IV test concept recognition. II, III and V use practice problems about concentration, density and mass balance. Ranked effects rotate between speed, storage, payout and research rate. These are gameplay bonuses. Saves preserve IDs, including the original four.
- To add five ranks, append a UTF-8 row to `src/main/resources/research.txt` and rebuild. Example: `General|units|Unit conversions|Expresses the same measurement in different units|study`. Use an existing discipline key, unique lowercase ID and unique topic title. Supported effects are speed, storage, yield and study. Preserve previous IDs and ordering to keep save compatibility. The compiler generates cross-branch prerequisites and the final node from the catalog.
- The network uses textbook-style discipline stripes. Gold means unlocked, green means available and red means locked. Select a technology to trace its prerequisites in cyan. Choose **Queue with prerequisites** to add missing projects in order.
- Open **Queue & equipment** to reorder projects, prepare challenges in advance and see animated progress for each discipline. Only the first project spends money and RP once its challenge is passed and resources are available.
- Install one dedicated instrument per room under **Research → Queue & equipment**. Look along the upper right wall for the animated Aster B10, Caldera P20 or Veyra S40. Each fictional manufacturer has its own finish. Research labs give 2× base output, or 3× with stable temperature. The bench analyzer, precision analyzer and automated spectrometer produce 1, 2 and 4 base RP per second respectively. Every 30 simulated seconds of active research there is a 20% chance of a 10 RP breakthrough across the site.
- Instruments keep their factory finishes. Manage them from the research panel only. A gold breakthrough banner appears in the lab and research panel. Press **R → Incident log** to review the latest 100 events. Graphite rows use gold for breakthroughs, blue for completed research, amber for warnings and red for faults.
- Press **P** or click **PLC** to edit the current line's automation. Enable automatic actions and spending to run the default filtration, dilution and delivery cycle. Automation starts off. Pause freezes it across the site. Research assignments suspend it on that line.
- Switch between ladder and node views. Each rung has a comparison contact, an optional second contact (**AND**, **OR**, **XOR**) or a single inverted contact (**NOT**) and an output. Green shows a true condition even when the controller is disabled. Drag a row to reorder it or drag its output node onto another row to exchange actions. Layout follows program order.
- **ALARM** monitors conditions even during filtration. The first matching alarm logs a warning when the alarm changes. Gas and leak are simulated test inputs that reset when the panel closes. They do not detect actual spills or gases. Test inputs can trigger programmed actions while enabled.
- Scroll through 37 built-in inputs, registers R0–R7 and physical probe channels CH0–CH7. Asterisks mark illustrative game values. The training solution assumes neutral pH (70 means 7.0) and pure dissolved dye, with estimated conductivity. Empty liquid readings show a dash and never match. Pressure, temperature, vibration and wear are game estimates. Utility totals count a nominal 900 W when filtering and 2 L feed water per start plus 1 L per dilution. Energy displays whole Wh.
- Select a sensor, comparison, threshold and action, then click **Add** or **Replace**. Rules run top to bottom. The first match acts once per update when the line is idle or holding a batch. Re-enable the controller after changing the program. Use **Reset cycle** to restore the defaults.
- For example, add **Delivered ≥ 5 → HOLD** and move it to the top to stop after five total deliveries. **STORE** requires a clear 2 L batch and a free slot. Site cash is shared across lines. Each line can store 64 rules.
- Open **P → PLC tools**. Select any of the six color swatches to change that line's palette. Active defaults to green, faults red, pending yellow, analog blue, digital purple and inactive gray.
- Choose a device and click **Place on grid**, then click an empty tile. Use **Inspect** to operate it. A cabinet opens the controller. Each sensor gets the first free channel CH0–CH7. Wired sensors need a cabinet on the same line. Wireless probes work directly. Removing a probe frees its channel for reuse. Built-in readings remain available without hardware.
- For an HMI, choose a displayed input and a click command before placement. ENABLE toggles PLC operation. Feed, filter and receiver modules start a batch, toggle the PLC and ship a matching batch respectively. The red STOP button freezes that line until reset, even after reload. Reset resumes the previous state. Control wiring is drawn automatically. Cabinets and devices occupy one tile each.
- **Copy layout** and **Paste layout** transfer applied rules, program, view and colors between lines in this session. Physical devices, runtime registers and stop state stay with their line. Applying a program or pasting resets registers and disables automation.
- **Example** loads editable sample code. Click **Apply program** and then enable automation. The program runs before ladder evaluation. Use one instruction per line and # for comments. Inputs can be sensor names, registers or numeric constants. Registers clamp to 0–1 billion and ladder contacts read whole numbers. Missing signals read as zero in function blocks and fail comparisons in ladder contacts.
- SET writes a register. ADD, SUBTRACT, MUL and DIV take two operands (division by zero returns zero). TIMER R1 IDLE 3 switches R1 on after three continuous simulated seconds of idle time. COUNT R0 MATCH counts rising edges. PID R3 FLOW 180 0.1 0.1 0 uses measurement, setpoint, proportional, integral and derivative gains. SPEED R3 applies a 10–100% filtration speed limit. Use separate registers for stateful blocks. Define a named block with SUB name and END, then use CALL name from main. Up to 128 expanded instructions.
- Press **E** or click **Power** to manage the current room. Choose DC, single-phase AC or balanced three-phase AC. Each room starts online with unlimited grid supply. Select a device and click a free tile to install it or move it. Each room supports one panel, breaker, fuse, transformer, battery and meter. The panel draws automatic connections. The meter displays grid watts. Cable colors are game conventions.
- Installed breakers and fuses limit load current. A trip suspends room production and research until reset or fuse replacement. Review requested current in Power first. A transformer doubles the AC load voltage with 95% efficiency. Resistance is the equivalent real resistance per phase. These are simplified game models.
- The 250 Wh battery charges from the grid at up to 500 W with 90% charge and discharge efficiency. Turn off grid supply to use backup. The battery cannot bypass a tripped circuit. The grid meter includes charging and conversion losses.
- Choose Valley, Coast or Highlands to set the site tariff. These are fictional region presets until the regional map is available. Costs accumulate across rooms and deduct whole dollars from the shared balance. Sandbox displays estimates without deductions.
- Press **W** or select **Water**. Compare the fictional regional supply with the room's delivered water. Choose the site region under **Power (E)**. Valley, Coast and Highlands cost $1.50, $3.25 and $2.10 per 1,000 L respectively. Intake charges carry forward until a whole dollar is due. Sandbox displays estimates only.
- Each room starts with unlimited municipal supply. Place a municipal connection to control the inlet. Closing it holds filtration without discarding the batch. Add a pressure regulator to cap pressure. Lower pressure slows filtration. Install a filter, reverse osmosis unit or distiller and toggle each stage independently. Choose the same device to move it. Blue shows cold water, red hot water, green purified water and orange steam.
- A successful start draws 2 L of usable water and dilution draws 1 L. Treatment lowers recovery, so the municipal meter includes treatment losses. The PLC water total counts delivered liters. Active treatment adds power demand per filtering line. Water quality readings model the selected supply and treatment settings, separately from the training dye solution. They are illustrative game values. Use W_TEMP, W_PRESS, W_HARD, W_TDS, W_PH, W_EC, W_DIRT, W_GAS and W_YIELD in the PLC.
- Press **T** to place or relocate thermal equipment on the current line. Reopen Thermal, select an installed device, choose its target and enable it. One device runs per line. Red marks heating and blue marks cooling. For a heat exchanger, select a different line with a batch in the same room. Heat flows from hot to cold. Powered devices draw from the room circuit. Ambient heat transfer continues through outages and emergency stops. Pause freezes the simulation.
- The closed training batch approximates water at fixed phase temperatures of 0 and 100 °C. The model tracks sensible and latent heat, ice, liquid, retained vapor, wall conductivity, insulation, and approximate expansion of condensed material. It omits pressure feedback and dissolved-solute shifts. Device limits and power ratings are gameplay parameters. The expanded volume is informational. Orders and dilution use nominal liters. Only liquid batches can process, ship, dilute or enter shared storage. Stored batches return at 21 °C.
- TEMP reports rounded Celsius, KELVIN reports tenths of a kelvin, and ICE and VAPOR report percentages. Use KELVIN for subzero program comparisons with nonnegative thresholds.
- Press **G** to install or move one of each gas device per room. Place a collection chamber first. It starts with air. Load helium or carbon dioxide into a cylinder and select Feed. Exchanging a cylinder returns its contents and closes its feed. A powered compressor fills a storage tank with air. Tank Feed connects it to the chamber. The regulator changes the inlet cutoff and the meter displays inlet flow.
- Yellow identifies general gas, blue compressed air and purple vacuum. Labels and arrows show service and direction. The vacuum pump removes gas. Ventilation exchanges gas with air. The scrubber captures carbon dioxide. Powered devices stop on grid and backup loss. Pressure-driven flows and mixing can continue. Pause freezes simulation time.
- The two-zone chamber compares ideal pressure with an optional approximate compressibility correction. It models temperature changes, density, buoyancy and diffusion. Add a 2 L sample from room water to model reversible dissolution. The sample stays in the chamber, separate from production batches. Gas quantities are in moles. Returned, exhausted, scrubbed and dissolved amounts count toward the balance. The model and markings are for gameplay.
- PLC inputs **G_PRESS**, **G_DENS** and **G_FLOW** report chamber kPa, mg/L and inlet mmol/s. Flow requires a meter.
- Press **N** or choose **Test** to place or inspect an analytical instrument. Choose a blind sample, room water, stored process water or stored training dye. A virtual 10 mL sample leaves inventory unchanged. Stored samples require that much accessible liquid in placed containers. Room water reflects regional supply and treatment.
- Calibrate to remove instrument bias. Rinse the pH probe, tare the precision balance or dilute a detector sample 2×. Each powered scan takes five readings. Yellow shows uncertainty, repeatability and estimated bias. Red means out of range. Dilution can bring an overloaded sample into range but may hide contamination below the detection limit.
- For blind samples, use a spectrophotometer, gas or liquid chromatograph, or mass spectrometer. Click the main peak, compare its position with the references and check your identification for 2 RP. The trace marker represents contamination. Wavelength, retention time and mass-to-charge plots use fictional signatures and simulated concentration equivalents. The visible-light strip approximates wavelength colors. Each instrument has its own blind sample. Version 17 preserves calibration, scans and solved samples. Earlier saves start without analytical equipment.
- Press **B** or choose **Mix** to place or inspect a mixer or reactor. Choose a training charge, adjust both amounts in mmol, then start. Speed can change during the run. Equipment efficiency, power use and jacket cooling vary. Flow reactors and inline mixers meter a charge over ten simulated seconds. Optional auto-sell and repeat starts another charge until disabled, out of funds or stopped by a fault.
- Chalk precipitation produces white calcium carbonate. The citrate example counts carbon dioxide and water. A fictional reversible blend demonstrates equilibrium, competing products and excess heat. Mass includes unreacted feed and all products, including released gas, but excludes solvent. Catalysts and inhibitors change simulated rates. Rates, heat, modifiers and fault thresholds are gameplay parameters.
- Yellow indicates a running reaction, green completion, purple equilibrium and red an uncontrolled reaction. The vessel ring is blue for heat absorption or orange for heat release. A failed charge has no payout. These samples are purchased and settled directly, separate from pipe and storage inventories. Version 16 saves remember devices, reaction progress, energy, repeat mode and completed cycles. Older saves start without mixers.
- Press **F** or choose **Separate**. Pick a machine, click **Place on grid**, then select an empty tile. Inspect a placed machine or press **F** again to adjust its settings. The campaign filter still works as before.
- Each separator takes a preset 1,000 g training sample ($20, free in Sandbox). Compare predicted purity and target recovery before starting. Blue indicates product, brown indicates residue. Sample windows show approximate component colors. Green requires at least 95% purity and 85% recovery, orange indicates lower recovery, and red indicates contamination. These thresholds and sample properties are game values.
- Vacuum and membrane filters use pore size, particle distribution, pressure and rising flow resistance. Replace a clogged element for $5. Centrifuges and separatory funnels use density differences. Distillation and fractional columns use boiling behavior. The evaporator/crystallizer tracks dissolved salt, crystals and condensate. Magnetic separators trade iron recovery against trapped sand.
- Powered units draw from the room circuit and pause during power loss. The funnel settles without power. Sell product and byproducts separately, or send uncontaminated water product to process-water containers (1 g per mL). Condensate is sold with residue. Collect both streams before changing settings or restarting. Save version 15 retains separator settings, progress, filter load, energy and pending collections. Earlier saves start with no separators.
- Press **I** to open shared inventory. Place reagent bottles, glass containers, plastic drums, stainless steel tanks, intermediate bulk containers, refrigerated units or pressure vessels. Select a container to see its band, formula, fill gauge and applicable gas warning.
- Enable automatic storage per room. PLC lines use their own STORE commands. Finished batches fill available dye containers across rooms first, then built-in slots. Four 500 mL bottles can hold one batch. Assign empty liquid containers to process water to supply new batches and dilution before drawing municipal water. Refrigeration uses electricity when filled but does not model spoilage. Transfer helium or carbon dioxide through a cylinder in the same room.
- Holding more than 90% capacity for 144,000 simulation ticks causes a seal leak. The PLC leak sensor reports the fault. Seal the leak and clean any spilled liquid to restore transfers. Released gas counts toward exhaust.
- Store clear undiluted 2 L training batches and retrieve them at any idle receiver. Factory save version 14 adds container contents, seal wear, spills and automatic storage settings. Previous saves retain built-in stock. Version 13 introduced gas equipment. The current format preserves gas equipment, mixtures, controls, thermal equipment, settings, batch enthalpy, water equipment, settings, consumption, regional costs, circuits, battery charge, grid energy, tariffs, accrued costs, equipment, stop state, colors, programs, register state, utility totals, gate settings, per-line automation, the incident log, queue, passed challenges, instrument tiers, breakthrough state, room controls, research assignments, points, upgrades and stock. Saves before version 13 start with no gas equipment. Existing batches from version 11 and earlier initialize at the room supply temperature. Version 10 saves retain their electrical settings and migrate prior water usage without new charges. Version 9 retains its hardware and programs. Versions 7 and 8 retain their automation settings. Version 8 retains utility totals and AND contacts. Earlier saves load with automation off. Utility totals start at zero before version 8. Version 6 keeps its incident log. Versions 5 and 6 keep their queues and instruments.
- Place equipment for each new line and start its batch individually. Lines run concurrently across rooms and floors with a shared balance and clock. Each line tracks its own orders and needs manual delivery. There is no fixed line-count limit. Available floor area, routes and machine performance constrain capacity. The manager lists each line's status. Inspect another line's machine to switch lines.
- New labs use 1×2 feed tanks and receivers and 1×1 filters. Placement outlines are green for valid and red for blocked. Select or Shift-click multiple machines to mark them blue. Press M or Move and click the destination of the group's upper-left corner. Escape cancels.
- Ctrl+C copies selected equipment, Ctrl+V enters paste mode. Click to place spares marked S. Select one spare and press A to swap it into the active line. Delete removes selected spares. Use Add line for another independent production line. Ctrl+Z and Ctrl+Y undo and redo up to 100 layout edits in this session. Finish and deliver the batch before editing.
- **Pipes / levels** sets elevation separately for each connection. Above-ground routing avoids other machines. Underground levels 1 and 2 pass beneath machines, displayed at different opacities. The router searches within the chosen layer, prevents same-layer overlap away from shared ports and rejects blocked edits.
- Open **Reference** or **Browse encyclopedia**. Search the periodic table by name, symbol or atomic number and filter by textbook family. Use **All materials** for compounds and mods. Try H2O, CO2, copper and oxygen. Drag molecular models to rotate. Escape closes the encyclopedia.
- Each element has a property table, family explanation and online Royal Society of Chemistry link. Additional offline content is selective. Seven sample illustrations and nine molecule models are schematic. Water and carbon dioxide have qualitative phase diagrams. Only compressed oxygen has example hazard pictograms. Missing data does not imply safety. Use the actual product SDS for hazards.
- References: [CIAAW abridged atomic weights](https://ciaaw.org/abridged-atomic-weights.htm) (central values only, no mass number substituted for missing standard weights), [RSC](https://periodic-table.rsc.org/), [NIST CO2](https://webbook.nist.gov/cgi/cbook.cgi?ID=C124389&Mask=8004), [OpenStax phase changes](https://openstax.org/books/college-physics/pages/13-5-phase-changes), [OSHA pictograms](https://www.osha.gov/hazcom/pictograms).
- Select **Inspect**, then click a placed machine. The panel includes a serial plate, graduated glass or a rotating filter, an amber reference vial, a pause switch and a **Lamp test**. Running is blue, idle white, warning orange and fault red. The five-second test previews critical flashing red. Critical incidents are not simulated yet. Pressure and temperature instruments are illustrative and glass optics are stylized.
- Open **Wall finishes** above the garage. Choose a color and painted, ceramic, steel, concrete or brick finish. Confirm and save the game to keep it. The factory save format loads standalone saves from versions 1–4 and centers old layouts while preserving footprints.
- The room simulates warm 3000 K lighting visually. Outlets and cables, drains, ventilation, workbench and cabinets, windows and doors, gauges, safety signs and overhead lights are scenery outside the playable grid. The lighting overlay leaves chemical samples unchanged.
- Use **Pipes / levels** in the bottom toolbar to set stainless steel, copper, white PVC or glass separately for each connection. Click Color to apply a tint or Natural finish to reset it. Finishes are cosmetic. Old saves default to steel. Save in the updated version to retain changes. Older builds cannot read the new save format.
- Wheel zooms into the garage. Middle drag pans. Keys 1–3 select machines. Right click cancels. Space pauses. Use Menu → Continue to resume.
- Save and Load game use three slots under `~/.chemstrap`. F5 overwrites the active slot (initially 1), F9 reloads it. One previous copy is kept as .bak. Save before closing or starting another game.
- Reference opens a searchable index of all 118 elements by name, symbol and atomic number plus starter materials. See [IUPAC](https://iupac.org/what-we-do/periodic-table-of-elements/). The blue training dye is fictional. This first model tracks a fixed order, not general chemical reactions.
- For a catalog mod, copy `mods/example.properties` to a unique filename and edit its UTF-8 name, formula and note. Restart and check Mod manager. Run from the repository root for external packs.
- Run `run-chemstrap.bat --check` for headless checks and screen renders under build. The developer panel currently reports simulation state.

The design below describes the target game. The current build uses Java2D prototype art, a multi-floor facility, simplified order accounting and manual saves. Regional simulation, advanced chemistry, sound, full mod tools and additional settings are future work.
## Game design and development plan

ChemStrap is a single-player, top-down 2D chemistry game. The player manages a laboratory from above, solves experiments, automates successful processes, and runs a business. The visual direction is realistic illustrated 2D. Content mods are part of the first playable build.

## Confirmed design decisions

Use laboratory white (#ECEFF1) and industrial green (#46C878) for industrial controls, white ceramic floor tiles and brushed stainless steel housings with machine-specific materials. Players choose pipe materials and colors.

| System | Player choice |
| --- | --- |
| Construction | Place equipment on a grid. |
| Connections | Route pipes, pumps and valves manually or use automatic connections. |
| Chemistry | Simulate temperature, pressure, concentration, purity, pH, solubility, electrical conductivity, states of matter and conservation of mass. |
| Starting location | 32 × 32 garage laboratory |
| Production | Concurrent lines without a hardcoded count limit |
| Expansion | Dimension-based pricing, floor buttons and continuous panning between connected rooms |
| Economy | Configurable fixed prices, dynamic supply and demand, and customer contracts with competitive bidding |
| Failures | Simulate accidents, spills, contamination and financial consequences. |
| Research | Unlock technology through a technology tree. |
| Identification | Configure difficulty from immediate identification to laboratory analysis of unknown samples. |
| World | Buy multiple properties across a regional map. |
| Time | Pause, 1×, 2×, 5× and 10× |
| Starting funds | Players choose their starting balance. |
| Bankruptcy | Difficulty settings determine what happens when the business goes bankrupt. |
| Raw materials | Commercial suppliers, naturally occurring resources, recycling and waste recovery, player-operated extraction facilities, and regional trading markets |
| Transfers | Materials move instantly between player-owned properties. |
| Unattended properties | Production continues while the player views another site. Report problems to the player. |
| Regional differences | Purchase price and usable space, local natural resources, electricity and water costs, distance to suppliers and customers, access to road, rail or shipping routes, local demand and selling prices |
| Equipment | Laboratory glassware, industrial processing machines, storage tanks and containers, heating and cooling equipment, filtration and separation equipment, electrical equipment, analytical instruments, and pumps, pipes and valves |
| Automation | Simple machine settings, programmable logic controllers (PLCs), conditional rules and sensors |
| Utilities | Unlimited electricity and water, billed by usage at regional rates |
| Inventory | One global inventory shared across all owned properties |
| Storage | Container capacity, material compatibility, temperature changes, pressure changes, contamination, evaporation, degradation over time and individual batch tracking |
| Chemical encyclopedia | Chemical names and formulas, molecular structures, periodic table, physical properties, educational reaction equations, hazard classifications and discovery history |
| Equipment customization | Upgradeable equipment tiers, interchangeable modules and custom equipment assembled from game components |
| Interface | Chemical encyclopedia, equipment inspector, live production graphs, financial dashboard, regional map, research tree, automation editor, material flow overlay and incident and notification log |
| Visual effects | Visible liquid levels, animated pipe flow, steam and vapor, bubbles and precipitation, color changes, equipment movement, dynamic lighting and shadows, spills and leaks, equipment wear and damage |
| Material appearance | Match real-world colors of gases, liquids, solutions, metals and other solids under the conditions shown. |
| Audio | Industrial ambience, individual equipment sounds, fluid and pump sounds, warning alarms and environmental sounds. No background music in the current scope. |
| Camera | Smooth continuous zoom from detailed equipment close-ups through the facility to the regional map |
| Measurements | SI and US customary units, scientific notation, automatic conversion and configurable measurement preferences |
| Calculations | Molar mass, mass and volume balances, density, concentration, energy balance, phase transitions, chemical equation balancing, solubility and saturation |
| Scientific information | Beginner descriptions, detailed scientific explanations, interactive graphs and charts, live calculations, and a switch between basic and advanced views |
| Saves and blueprints | Manual saves, configurable autosaves, multiple save slots, automatic backup rotation, quick save and quick load, and saving and sharing equipment blueprints |
| Graphics settings | Windowed, borderless fullscreen and exclusive fullscreen modes, adjustable resolution and UI scaling, configurable FPS limit, individual visual effect toggles and graphics quality presets |
| Developer and sandbox tools | Unlimited money and instant research toggles, material and equipment spawning menus, a toggle to disable equipment failures, simulation performance monitor, debug console and simulation event logs |
| Main menu | Continue, New career, Campaign, Sandbox, Load game, Mod manager, Settings, Developer tools and Credits |
| Initial encyclopedia | All 118 elements, common compounds, industrial materials, minerals and ores |
| Development order | Playable foundation first |

## Proposed implementation

The following mission, controls, technical choices, and milestones are proposals for playtesting.

### Equipment and automation

Start with simple machine settings in the garage. Let players add sensors and conditional rules, then use PLCs to coordinate multiple machines. For example, a collection tank can signal the feed pump to stop when full and resume when space becomes available.

Charge each site for the electricity and water it consumes at its regional rates. The ledger shows usage, rate and total by property.

### Shared inventory and storage

Use one inventory view across all properties. Each quantity belongs to a tracked batch in a container. The global total sums those quantities. Any owned site can draw available stock instantly. Check destination capacity and compatibility before moving material. Update the source and destination together so two sites cannot spend the same stock.

Track each batch's condition in storage, including at unattended sites. Reflect losses and quality changes in the global view. Record where evaporated material goes for mass accounting.

### Regional operations

Show all six regional factors side by side before purchase. Use distance and transport access to calculate external trade costs while keeping transfers between owned sites instant. Show the resulting cost before the player accepts a trade.

List incidents from every property in one panel. Each alert names the site, identifies the affected equipment and opens its location. Unaffected equipment continues running.

## First mission — The cloudy shipment

In the garage laboratory, a customer orders three clear blue batches. The starter stock contains water, suspended grit, and a fictional soluble blue dye. The player can inspect a sample, pour a test batch, filter it, and compare the result against the order. An ordinary particle filter catches the grit while dissolved dye passes through. The notebook shows where each component went and labels the fictional dye.

The first accepted sample saves the player's settings as a production preset. Place a feed tank, filter, and collection tank on the garage grid, connect their ports manually or automatically, and apply the preset. A second order asks for a lighter shade. Adding water changes the concentration and the volume. The player must account for available tank space and the cost of a second delivery.

- The order panel shows remaining volume, acceptable dye concentration, clarity, payout, and estimated costs.
- The inspector shows known component amounts, flow direction, capacity, and the reason a machine stopped. It marks untested properties as unknown.
- Failed batches can be reworked. A full tank pauses upstream transfer. No material silently disappears.
- The first mission ends when the customer accepts three batches and the ledger shows revenue, costs, and profit. The second order tests whether players can use the same equipment for a new specification.

## Modes

- Career starts in a garage laboratory with one bench and a player-selected balance. Reinvest profits in floor space, instruments, and larger equipment. Unlock new tools through the technology tree and purchase additional sites on the regional map.
- Sandbox opens the full catalog with optional costs and unlimited test supplies.
- Campaign uses authored scenarios with constraints, optional hints, and replayable objectives. The first scenario teaches separation. Later scenarios introduce concentration, phase changes, and recycling.

All modes use the same simulation and content definitions.

## Proposed scientific interface

Keep one internal set of SI values. Convert inputs once and round only for display. Allow unit preferences and scientific notation to change independently. Show units beside every measurement and on chart axes.

Use one simulation snapshot for both views. Basic view explains the result in plain language. Advanced view shows the formula, substituted values, units and assumptions. Keep the same batch and time range selected when switching views. Let players inspect points on a graph to see the calculation for that moment.

For example, select a tank to see how much room remains. Switch to advanced view to inspect mass, density and occupied volume. Recalculate volume when density changes instead of assuming that mixture volumes always add.

## Presentation and controls

Let players open the encyclopedia from a known material in the inspector. Keep unidentified samples anonymous until the selected difficulty permits identification. Label fictional content clearly.

Use the inspector to preview tier upgrades, swap compatible modules and assemble custom equipment. Show changes in capacity, utility use and cost before purchase. Let players follow an incident to the affected machine, trace its connections on the material flow overlay and review its production history.

Use illustrated overhead equipment with consistent light, contact shadows, visible tank levels, moving flow indicators, and distinct silhouettes. Keep labels readable at different zoom levels. Show quality with numbers and icons as well as color.

Pan with middle drag or WASD, zoom at the pointer with the wheel, click to inspect or place, R to access research, and Escape to cancel. A build palette sits along the bottom. Selecting a machine opens a side inspector. A bench view allows manual experiments without leaving the floor. Offer pause, 1×, 2×, 5× and 10×. Advance more fixed simulation steps at higher speeds so calculations stay consistent.

### Material appearance and visual effects

For each real material, record a reference source and the conditions it describes. Use published chemistry references and documented photographs under known lighting. Record phase, concentration, temperature, surface finish and oxidation state where relevant. Check transparency, opacity, luster and color under neutral lighting before testing dynamic lighting. Flag unverified appearances during development. Keep fictional palettes clearly identified.

Render colorless gases without an artificial tint. Use optional labeled flow arrows or outlines to locate them. Show visible droplets separately from transparent vapor. Keep overlay colors out of the underlying material artwork. In close-up, show suspended particles, settled precipitate and changes in liquid level as the simulation changes.

### Camera and sound

Keep the pointer anchored during smooth zoom. Transition from equipment details to facility layouts and regional property markers. Preserve the selected site when zooming back in. Crossfade nearby machine sounds into wider environmental ambience as the camera pulls away. Keep alarms audible over equipment and pair them with visible incident alerts.

## Proposed settings and save behavior

Keep manual saves separate from rotating autosaves and quick saves. Show the property, play time, timestamp and required mods before loading. Export equipment blueprints as portable data files with module IDs, layout and settings. Preview missing parts or incompatible mods before placing a blueprint.

Offer a timed return to the previous display mode if the player cannot confirm a change. Keep UI scaling independent of camera zoom. If exclusive fullscreen is unavailable, explain why and offer borderless mode.

Keep sandbox overrides local to each save. Show active overrides in the save preview. Let the performance monitor report frame rate and simulation tick time separately so players can diagnose slowdowns at 10× speed.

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
3. Production floor. Test grid placement, rotation, removal, manual routing and automatic connections. A full output pauses flow and resumes after space becomes available. Manual and automated batches give matching results.
4. Business and persistence. Complete the first order, receive payment once, save mid-transfer, and resume with identical balances and material totals.
5. Modes and art. Play the first campaign scenario, expand a career laboratory, and experiment in sandbox. Verify readability at common window sizes and zoom levels.
6. Chemistry and identification. Test all nine properties with reference cases. Verify that difficulty controls what the inspector reveals and that analysis updates the notebook.
7. Economy and failures. Exercise all three economy settings. Simulate a spill, trace contamination, account for spilled mass and charge cleanup costs once.
8. Regional progression. Unlock a technology, buy a second property, switch sites and reload. Check that both sites retain their equipment and display the same global stock totals. Compare the six regional factors across two properties. Transfer stock instantly and verify that the combined quantity stays constant. Trigger a fault at an unattended site and verify that the player receives an alert while unaffected equipment keeps producing. Verify pause freezes all sites and equal simulated durations produce matching results at every speed.
9. Career settings and sourcing. Verify the opening ledger matches the selected balance. Trigger bankruptcy at each difficulty and check that the selected rules survive a reload. Obtain materials from each of the five sources and reconcile inventory and costs.
10. Equipment and automation. Check that all eight equipment categories appear in the catalog. Test manual settings, sensor rules and PLC control separately. Verify that electricity and water remain available across properties under simultaneous demand.
11. Billing and storage. Run identical loads at two different regional rates and compare ledger charges. Have two sites request the last batch at once and verify that neither stock nor charges are duplicated. Check capacity, compatibility, temperature, pressure, contamination, evaporation, degradation and batch history across a save and reload.
12. Encyclopedia and equipment. Check all seven reference categories and confirm that links respect identification difficulty. Upgrade a machine, swap a module and assemble a custom unit. Verify that all three changes survive a reload.
13. Interface. Open each of the nine panels or overlays. Follow an incident to a machine, compare flow with its live graph and verify that the financial dashboard reflects its operating costs.
14. Visual fidelity. Review all nine effects. Compare reference scenes for a gas, a solution at different concentrations, a metal and a precipitate against their documented appearances. Confirm that disabling overlays removes all artificial flow colors. Check the reference record for every real material before release.
15. Camera and audio. Zoom continuously from one machine to the regional map and back. Verify selection, labels and all five audio categories during the transition. Confirm that muted audio leaves visual alerts available.
16. Measurements. Test round trips between SI and US customary units, including temperature offsets. Toggle scientific notation and reload saved preferences. Confirm that changing display settings leaves the underlying simulation unchanged.
17. Scientific views. Check all eight calculation categories against known examples. Compare basic and advanced results for the same batch and timestamp. Confirm that graph points match live readings recorded at that time.
18. Saves and blueprints. Exercise all six features across two slots. Verify that backup rotation preserves manual saves, restore a backup and import an exported blueprint into a different world.
19. Graphics. Test all three window modes where supported, resolution rollback, UI scaling, FPS limits, presets and individual effects. Verify settings after restart.
20. Sandbox. Exercise all eight tools. Confirm that overrides stay with the correct save and that spawned objects appear in the event log. Compare simulation performance at 1× and 10×.
21. Release checks. Test Windows launch from a folder with spaces, packaged resources, missing mods, backup recovery, and a long automated production run.

