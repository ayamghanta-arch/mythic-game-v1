# MYTHIC STAFF CHRONICLES — AAA 3D Action-RPG (Android / Mobile-First)
## Master Development Prompt for Google AI Studio (Three.js / WebGL Android App)

**Role:** Act as a Principal AAA Action-RPG Systems Architect, Combat Designer & Technical Graphics Director.  
**Task:** Build a complete, playable, 60-FPS, **Landscape-locked Android 3D Action-RPG** heavily inspired by *Black Myth: Wukong* (original IP name/assets, zero copyrighted trademarks). Use my attached reference images strictly for the **hero character design, staff weapon, monsters/bosses, and environment aesthetic**.

---

## 1. ORIGINAL IP & VISUAL DIRECTION (Reference Image Override)
- **Game Title:** **MYTHIC STAFF CHRONICLES** *(Placeholder — replaceable anytime)*
- **Strict Asset Rule:** Recreate the exact **UI layout, camera feel, combat rhythm, cutscene flow, and boss-fight intensity** of *Black Myth: Wukong*, while designing all **characters, armor, staff, and monsters** strictly according to **my attached reference pictures**.
- **Atmosphere:** Ancient mist-shrouded mountain temple ruins, mossy stone stairs, broken towering statues, drifting golden autumn leaves/embers, and heavy volumetric sunbeams cutting through dense forest fog.

---

## 2. A-TO-Z STORYLINE & CHAPTER PROGRESSION (Cutscene-Driven Journey)
Follow the exact **journey-to-reclaim-lost-relics** narrative structure, chapter beats, and cinematic cutscene pacing:
1. **Prologue Cutscene (The Legend & The Fall):**
   - A cinematic opening overlooking golden mountain clouds. An ancient, undefeated warrior faces a colossal heavenly army. At the climax, a blinding seal binds him into stone—scattering **6 Sacred Relics** across distant realms.
   - Transition straight into playable control as **The Chosen Heir** (modeled from my hero reference image), setting out from the silent mountain path with only a wooden/iron staff.
2. **Chapter 1 — The Whispering Forest & Black Wind Peak:**
   - **Exploration & Shrine:** Introduce **Keeper's Shrines** (resting refills HP/Gourd, saves checkpoint, and unlocks spells).
   - **Key Encounters:** Minor patrol demons → Mini-boss guardian at the bridge → **Main Boss (The Shadow Bearer / Flame Keeper)** inside a burning temple courtyard.
   - **Cutscene Finale:** Defeating the boss shatters a corrupted vessel and reveals the **1st Sacred Relic** alongside a cryptic painted-scroll cinematic explaining the cost of greed.
3. **Chapter 2 — The Scorched Dunes & Fallen Citadel:**
   - Shifting atmosphere to sunlit canyons, swirling sandstorms, and ruined stone forts.
   - **Boss Duel:** Fast-paced desert monarch wielding wind and stone shockwaves; **2nd Relic** unlocked after a mid-fight sandstorm Phase 2 cutscene.
4. **Chapter 3–5 Progression Structure (Modular Chapters):**
   - Build the chapter loader cleanly so additional biomes (**Frozen Peak Monastery**, **Underworld Silk Caverns**, **Ashen Flame Mountain**) and their respective boss cutscenes, NPC storytellers, and relics can plug right in without rewriting the core engine.
5. **Finale & Secret Ending Hook:**
   - Returning to the summit with the collected relics triggers the final confrontation against the **Stone Sentinel / Mirror Self** inside a tranquil flooded sky arena, culminating in the dramatic crown/freedom cutscene.

---

## 3. EXACT WUKONG-STYLE COMBO, STANCE & COMBAT SYSTEM
Implement crisp, responsive, **weighty melee combat** (never floaty button-mashing):
1. **Light Attack Combo (5-Hit Chain):** Fluid staff swings with forward momentum, sweeping golden/amber motion trails, hit-stop micro-freeze (`40–60ms` on heavy hits), and subtle camera punch.
2. **Heavy Attack & Focus Points (3 Orbs):**
   - Landing Light Attacks and **Perfect Dodges** fills the **Focus Meter** up to **3 glowing Focus Points (orbs)**.
   - Holding/Tapping **Heavy Attack** consumes accumulated Focus Points to unleash a devastating, leaping **Overhead Staff Slam** (damage & shockwave scale dramatically with 1, 2, or 3 orbs).
3. **3 Switchable Staff Stances (Compact Radial / Pill Toggle):**
   - **Smash Stance:** Balanced wide sweeping combos + leaping heavy slam.
   - **Pillar Stance:** Perched balance atop the extended staff to dodge ground sweeps, then slam down.
   - **Thrust Stance:** Long-range piercing staff strikes + quick step-back counter.
4. **Perfect Dodge (Afterimage Ghost Effect):**
   - Timed dodge right before an enemy strike triggers a **brief slow-motion flash**, leaves a **golden translucent afterimage clone**, grants instant invincibility frames (`i-frames`), and awards **large Focus Meter gain**.
5. **Spells & Gourd Healing (Cooldown-Based):**
   - **Immobilize Spell:** Freezes the enemy/boss in place momentarily with glowing golden runes so the player can land a full combo.
   - **Cloud Step / Decoy:** Quick dash leaving a mist decoy while repositioning behind the boss.
   - **Healing Gourd (Sips Counter):** Restores HP with a quick animation (limited charges, refills at Shrines/Checkpoints).

---

## 4. WUKONG-STYLE MINIMALIST AAA HUD (Android Landscape 16:9)
Keep the screen **clean, dark-gold/stone-textured, and completely unobstructed**:
- **Bottom-Left (Compact Vitality Cluster):**
  - **HP Bar** (crisp crimson-white bar with smooth trailing damage bar).
  - **Stamina Bar** (thin golden-green strip directly below HP).
  - **Mana Bar** (thin glowing azure-blue strip below Stamina).
  - **Healing Gourd Icon** next to the bars showing remaining sips (`e.g., 4`).
- **Bottom-Right (Focus & Stance Cluster):**
  - **3 Glowing Focus Orbs** + circular **Focus Charge Ring**.
  - Touch-friendly **Light Attack**, **Heavy Attack**, **Dodge**, and **Lock-On** buttons positioned ergonomically for thumbs.
  - Small **Spell Bar** (`Immobilize`, `Cloud Step`) tucked cleanly above the main buttons.
- **Top-Center (Boss Health Bar — Appears ONLY in Boss Arena):**
  - Wide, sleek dark-bar with **Boss Name & Title** floating above it, plus smooth delayed white/gold damage drain.
- **Top-Right:** Minimal **Pause / Chapter Select / Graphics Quality / Audio Mute** icon.

---

## 5. BOSS AI & ARENA DESIGN (Epic Soulslike Duel)
- **Arena:** Circular weathered stone courtyard encircled by ancient pillars, flickering braziers, glowing mist, and fallen leaves.
- **Boss Behavior (Multi-Phase):**
  - **Phase 1:** Telegraphed sweeping attacks, leaping slams (visible wind-up posture + weapon glint), and short combo chains so skilled players can read and **Perfect Dodge**.
  - **Phase 2 (Below 50% HP):** Dramatic roar cutaway, camera shake, glowing enraged aura, faster multi-hit combos, and **ground shockwave rings** requiring jump/Pillar Stance or Perfect Dodge.
- **Stagger & Death:** Breaking the boss's poise triggers a brief stagger window for massive damage. Defeating the boss triggers a slow-motion final hit, particle burst, and a sleek **`FOE VANQUISHED`** gold calligraphy banner.

---

## 6. TOP-NOTCH HIGH-POLY MODELING, LIGHTING & PBR GRAPHICS
Ignore low-poly shortcuts—deliver **console-grade visual fidelity inside WebGL / Android**:
1. **Procedural PBR Materials (`MeshPhysicalMaterial` / `MeshStandardMaterial`):**
   - Separate roughness/metalness/bump maps for **weathered mossy stone**, **forged blackened iron**, **engraved gold trim**, **layered leather/cloth armor**, and **glossy obsidian eyes**.
   - **Contact Ambient Occlusion (AO):** Grounded dark contact shadows beneath feet, pillars, and debris so nothing ever floats.
2. **Detailed 3D Geometry (Zero Flat Boxes):**
   - Use **beveled edges**, **curved `CatmullRomCurve3` / `TubeGeometry` horns, robes, tails, and weapon engravings**, **tapered anatomical limbs with shoulder/elbow/knee joints**, and **layered cloth/armor plates**.
   - **Vegetation:** Branching curved trees with layered **alpha-cutout leaf cards** swaying gently in the wind.
3. **Cinematic Lighting & Post-Processing:**
   - **`THREE.ACESFilmicToneMapping`** + high-res **`PCFSoftShadowMap` (`2048x2048+`)**.
   - **Volumetric God-Rays** piercing down through mountain mist and tree canopies.
   - **Emissive Bloom (`UnrealBloomPass`)** on Focus orbs, weapon trail arcs, Immobilize runes, flickering temple braziers, and boss enraged eyes.
   - **Dynamic Particle Systems:** Drifting embers, floating pollen/dust motes, swirling leaves around footsteps, and impact spark bursts on every staff hit.

---

## 7. ANDROID TOUCH, CAMERA & PERFORMANCE
- **Camera:** Smooth third-person over-the-shoulder orbit camera with **Target Lock-On** button (smoothly frames both player and boss).
- **Controls:**
  - **Left Thumb:** Responsive floating virtual joystick.
  - **Right Screen Drag:** Smooth camera rotation (disabled while locked on).
  - **Right Thumb:** Light, Heavy, Dodge, Spell, and Gourd buttons with subtle **haptic vibration (`navigator.vibrate`)** on heavy hits and Perfect Dodges.
- **Audio (Web Audio API — Zero Broken External Files):** Synthesized heavy wood/iron staff whooshes, metallic parry clangs, deep cinematic drum impacts, wind ambience, and boss roar bass drops.
- **Quality Toggle:** `High (AAA Effects)` / `Balanced (60 FPS Android)` inside Pause menu.