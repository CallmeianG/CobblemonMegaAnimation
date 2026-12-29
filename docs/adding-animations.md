# Adding your own Mega Evolution animations

*Versión en español: [anadir-animaciones.md](anadir-animaciones.md)*

Cobblemon Mega Animations picks the player animation from the **activator** the player has equipped (Mega
Bracelet, Lysandre's ring, Maxie's glasses...). Everything is data-driven: you can add or replace animations with a
resource pack and a data pack, without touching any code.

An animation is made of two files:

| File | Where | Who needs it | What it is |
|---|---|---|---|
| The animation | `assets/<namespace>/player_animations/<name>.animation.json` | **Every client** (resource pack) | The movement itself, exported from Blockbench |
| The activator entry | `data/<namespace>/activator_animations/<file>.json` | **The server** (data pack) | Which items use the animation, and its timing |

`<namespace>` is any lowercase id of your own, for example `mypack`. Do not use `megaanim` unless you want to
replace one of the mod's files (see [Replacing a built-in animation](#replacing-a-built-in-animation)).

> On a server, the data pack goes on the server and the resource pack must be installed by every player (or sent as
> the server resource pack). A player without the animation file just sees nothing.

---

## 1. Make the animation in Blockbench

1. Open [Blockbench](https://www.blockbench.net/) with a player model (rig) whose bones use the names in the table
   below. You can also open one of the mod's animations to start from it (*Animation → Import Animations*); the bone
   names have to match for the import to work.
2. Animate. Keep the animation **not looping**.
3. Export it as `<name>.animation.json` (*Animation → Export Animations*). The mod reads this Blockbench/GeckoLib
   format directly.

### Bones

| Bone | Moves |
|---|---|
| `head` | the head |
| `torso` | the upper body (chest) |
| `body` | **the whole player** (use it to crouch, jump or lean) |
| `right_arm`, `left_arm` | the arms |
| `right_leg`, `left_leg` | the legs |
| `right_arm_bend`, `left_arm_bend`, `right_leg_bend`, `left_leg_bend` | elbows and knees (X = how much it bends, Y = which way) |

Other bone names are ignored. Elbows and knees work out of the box: the mod ships bendy-lib.

### Tips learned the hard way

- **Check poses in game, not only in the Blockbench preview.** Some rotations do not match the preview:
  - With the arm hanging down, the Z rotation is mirrored: `right_arm` Z+ opens outwards, `left_arm` Z- opens
    outwards.
  - With the arm raised to the front (X ≈ -90), Z only twists the arm. To bring a raised hand towards the centre use
    **Y**: `right_arm` Y negative, `left_arm` Y positive.
  - Elbows bend naturally with **negative X**.
- **Do not bend the limb that wears the activator.** Accessories draws the item on the whole arm or leg; if the
  elbow or knee is bent, the ring or anklet floats where the straight limb would be.
- **Easing** (`"easing": "easeInOutSine"` and similar) applies to the segment that *leaves* that keyframe.
- The animation id is `<namespace>:<animation name inside the file>`, **not** the file name. Two files containing an
  animation with the same name overwrite each other.
- The folder is `player_animations` (plural).

### Write down three numbers

- **Length in ticks:** `animation_length` × 20, rounded up (3 s = 60 ticks).
- **Key tick:** the moment the activator shines (the arm is up, the stone is shown...). This is when the Pokémon
  transforms.
- **Activator position** in that pose (see below).

---

## 2. Write the activator entry

Create `data/<namespace>/activator_animations/<file>.json`:

```json
{
  "activators": ["mega_showdown:mega_bracelet", "#mypack:my_bracelets"],
  "animation": "mypack:my_raise",
  "duration_ticks": 60,
  "transform_at_tick": 27,
  "hold_loop_from_tick": 20,
  "activator_position": [-0.5, 1.82, 0.0]
}
```

| Field | Required | Meaning |
|---|---|---|
| `activators` | yes | Item ids that use this animation. An id starting with `#` is an item tag. Can be empty. |
| `mechanic` | no | Battle mechanic: `mega` (default), `z_move`, `dynamax` or `tera`. An activator can have one entry per mechanic. All four play in battle. |
| `animation` | yes | `<namespace>:<animation name>` from step 1. |
| `duration_ticks` | yes | Length in ticks, 1 to 1200. |
| `transform_at_tick` | no | Key tick, from 0 to `duration_ticks - 1`. In battle the animation **holds this pose until the Pokémon has transformed**, then finishes. Without it, the animation plays straight through. |
| `hold_loop_from_tick` | no | While holding, loop the stretch from this tick to `transform_at_tick` instead of standing still. Must be smaller than `transform_at_tick`. Make both ends the same pose so the loop does not jump. |
| `activator_position` | no | `[right, up, forward]` in blocks from the player's feet: where the activator is in the key pose. The orb of light forms there. Each value between -3 and 3. Default: in front of the chest, `[0, 1.2, 0.25]`. |

Unknown fields are ignored. A broken file is skipped with a warning in the log; it never crashes the game. A wrong
optional field is ignored on its own.

### Several animations for one activator

With `variants` (optional), each use rolls a die and plays one at random, never repeating the last one:

```json
{
  "activators": ["mega_showdown:mega_bracelet"],
  "animation": "mypack:pose_1",
  "duration_ticks": 60,
  "transform_at_tick": 27,
  "variants": [
    { "animation": "mypack:pose_2", "duration_ticks": 50, "transform_at_tick": 20 },
    { "animation": "mypack:pose_3", "duration_ticks": 60, "transform_at_tick": 30 }
  ]
}
```

The entry's own animation is number 1 and the variants are 2 and up. A variant takes the same fields as the entry, except
`activators`, and inherits nothing from it. The last number is saved with the player.

### The joke animation

Before anything else, every activator rolls a separate 100-sided die: on a 67, the joke animation plays instead (the "67"
meme). It comes from `joke.json` for Mega Evolution, `joke_tera.json` for Terastallization, `joke_dynamax.json` for Dynamax and `joke_z_move.json` for Z-Moves:
normal entries with an empty `activators` list. Your pack can replace them with the same path. The 6 and 7 effects only go with the mod's own
animations. To see them as an operator: `/megaanim test` with `megaanim:six_seven`,
`megaanim:six_seven_tera`, `megaanim:six_seven_dynamax` or `megaanim:six_seven_z_move`.

### One animation per Z-Crystal

In entries with `"mechanic": "z_move"`, the optional `crystals` field gives each crystal its own animation. The key is the
crystal id or the type, and the value takes the same fields as a variant:

```json
"crystals": {
  "fire": {"animation": "mypack:fire_dance", "duration_ticks": 118, "transform_at_tick": 96},
  "mega_showdown:pikanium_z": {"animation": "mypack:pikachu_dance", "duration_ticks": 141, "transform_at_tick": 119}
}
```

The crystal id is checked first, then its type; with neither, the entry's own animation plays. The mod ships `z_<type>` and
`z_<crystal>` (`z_fire`, `z_pikanium`...), plus the same ones starting with `omni_ring_` for the Omni Ring. To preview them as an
operator: `/megaanim test megaanim:z_fire`.

### The Omni Ring and mechanics

The Omni Ring works for every mechanic, so it has one file per mechanic: `omni_ring_mega.json` (with
`"mechanic": "mega"`), `omni_ring_tera.json`, `omni_ring_dynamax.json` and `omni_ring_z_move.json`. When looking for an animation, each mechanic only
looks at its own entries. Each one's default entry is `megaanim:default` for Mega Evolution and
`megaanim:default_<mechanic>` for the rest.

Mega Showdown draws the Omni Ring on the wrist of the **main arm** (the right one), not on the left like the bracelets.
Keep it in mind for the pose and for `activator_position`.

### Which entry wins

1. An entry listing the **exact item**.
2. An entry listing a **tag** that contains the item (first file by id).
3. The **default** entry, `megaanim:default` (also used when nothing is equipped).

If two files list the same exact item, the log warns you and the first one by id wins.

### Finding `activator_position`

In the mod's own animations the orb starts at that point and follows the body part wearing the accessory. In yours it
stays there.

Start from a similar built-in activator and adjust in game:

| Activator | Value |
|---|---|
| Bracelet on the raised left wrist | `[-0.5, 1.82, 0.0]` |
| Ring, left hand to the front | `[-0.37, 1.37, 0.6]` |
| Pendant on the chest | `[0.0, 1.2, 0.22]` |
| Glasses, right side of the head | `[0.28, 1.68, 0.3]` |
| Tiara, bow on the upper left | `[-0.15, 1.9, 0.12]` |
| Anklet (pose with the leg raised) | `[0.12, 0.75, 0.32]` |

For reference: 1 block = 16 pixels; the head goes from 1.5 to 2 blocks high.

---

## 3. Test it

1. Put the resource pack in `resourcepacks/` and enable it, and the data pack in the world's `datapacks/` folder.
2. Run `/reload`. The log shows `Animaciones por activador cargadas: N` plus a warning for anything that was ignored.
3. As an operator, equip the activator and run `/megaanim test` (it plays the animation of the equipped activator),
   or `/megaanim test mypack:my_raise` to play any animation by id.
4. In a real battle, check that the pose holds while the Pokémon transforms and that the orb sits on the activator.

`/megaanim test` does not hold the key pose (there is no Pokémon transforming), so the finale plays right at the key
tick.

---

## Replacing a built-in animation

Use the same path as the mod's file and your pack overrides it. For example, a data pack with
`data/megaanim/activator_animations/default.json` replaces the default entry.

Built-in entries (`data/megaanim/activator_animations/`): `default`, `bracelets`, `lysandre_ring`, `archie_anchor`,
`diantha_mega_charm`, `maxie_glasses`, `lisia_mega_tiara`, `zinnia_mega_anklet`,
`korrina_glove`, `may_bracelet`, `brendan_mega_cuff`, `mega_ring`, `omni_ring_mega`, `omni_ring_tera`, `omni_ring_dynamax`, `omni_ring_z_move`, `tera_orb`, `dynamax_band`, `z_ring`, `joke`, `joke_tera`, `joke_dynamax`, `joke_z_move`.

## Wins and losses

The animations for winning or losing against another player don't use packs: each player adds their own.

1. Make the animation as in [step 1](#1-make-the-animation-in-blockbench). Emotecraft ones (`.json`) work too.
2. Open the menu (**K** key) → *Wins and losses* → *Victory animation* (or *Defeat animation*).
3. Drop the file on the window. Or use *Open folder* (`config/megaanim/animations`), copy it there and press *Reload*.
4. Pick it in the list: it shows in blue, with the name of the file.

- The **first** animation in the file is used.
- It lasts **15 seconds** at most; a loop repeats for at least 5 seconds or one full round.
- Maximum size: 512 KB, and 30 KB once compressed. The built-in ones are about 10 KB, so there is plenty of room.
- Others see it without installing anything: the server sends it. It gets the general effects and camera.
- The item in your hand and your accessories are hidden while it plays, so you can move the body in any way. They come
  back when it ends.
- Emotecraft `.json` files work; `.emotecraft` files do not.
- A server can turn them off with `/gamerule megaanimCustomAnimations false` (a random one plays instead), and each player
  can hide other players' ones in that same section.

## Licensing your animations

The mod's own animations are CC0. If you share yours, pick a license (CC0 or CC-BY 4.0 are good choices) and do not
include assets from Nintendo, Game Freak or The Pokémon Company.
