# Bau.Steinchen Utilities

Minecraft 1.21.1 (NeoForge) mod with extra blocks for building and decorating.

## Blocks

- **Stadium Floodlight**: lamp panel that lights up an area about 30 blocks long and wide in front of it, from straight ahead to steeply down. Minecraft caps light at level 15, so the floodlight places invisible light sources in its beam. They only replace air, stop at solid blocks and disappear when the floodlight is broken. Mount it on a wall or put it on a mast; placing one against another continues the panel, with the same direction and without the mounting arm.
- **Stadium Seat**: folding seat mounted on the side of a block. Players walk through it; right-click to fold it down and sit.
- **Railed Stadium Seat**: the same seat with a railing behind it. The railing blocks movement like a fence.
- **Padded Stadium Seat**: an armchair with thick cushions and armrests that does not fold up. Placed on top of a block it stands on a foot, with the seat at half a block. Seats next to each other (same direction and height) share the armrest between them.
- **Padded Stadium Slab Seat**: the armchair on a slab, with the seat at the height of a full block. The slab is a copycat like the step below. Alternate it with the plain armchair for cinema rows that rise by half a block.
- **Stadium Step Seat**: a stair step with a seat on it for building stands. Right-click it with a full block to give the step that block's texture (copycat); the block is given back when the step is broken or gets another texture.

Aiming at the upper half of a wall places a seat half a block higher, for flatter stands built with slabs.
Clicking the top of a block stands a seat on it, facing you. Seats work on any block (also slopes and other partial blocks) and stay when the block they were placed on is replaced.
Right-click a seat with a dye to recolor it (placed seats only; the item stays yellow). A dye in the off hand is used automatically when placing a seat.

## Building

```
./gradlew build       # jar in build/libs
./gradlew runClient
```

Releases: see [RELEASING.md](RELEASING.md).
