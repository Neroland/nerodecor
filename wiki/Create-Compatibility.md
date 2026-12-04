# Create Compatibility

NeroDecor ships one optional block tag for the [Create](https://github.com/Creators-of-Create/Create) mod. It is
plain data: NeroDecor does not depend on Create, and the tag loads only when Create is installed. Without Create it
is skipped silently.

Create itself is available for **Forge 1.20.1**, **Fabric 1.20.1** (Create Fabric) and **NeoForge 1.21.1**, so the
tag works on those three versions of NeroDecor. NeroDecor adds no Create recipes.

## Contraptions

The **Chroma Hub** is tagged `create:non_movable`, so a Create contraption leaves it in place. A hub's network is
recorded against the hub's place in the world, together with every block it controls, and the network goes dark
when the hub is not where the record says. To move a hub, break it and place it again: the hub item carries its
network and layout with it (see the [Chroma Guide](Chroma-Guide.md)).

Every other NeroDecor block can ride a contraption, hull, panels, glass, doors, holograms and wall screens included.
A Chroma-linked block that rides a contraption shows its own colour at its new spot; link it again with the Chroma
Linker if you want the hub to colour it there.
