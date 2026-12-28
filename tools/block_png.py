"""PNG bytes of a finished block texture.

The texture harnesses keep every output in memory first (to compare it with the disk and the manifest), while
`neroland_style.save_block` writes a file. This is the one bridge between the two: it lets save_block finish, mark
and write the image in a temporary folder and returns those bytes. Used by gen_textures.py, gen_luminous.py and
gen_collections.py for everything under textures/block; item art does not go through here.
"""
import os
import tempfile

from neroland_style import save_block

NAMESPACE = "nerodecor"


def block_png_bytes(img, rel):
    """Bytes of `img` as the finished block texture `rel` (its file name decides how it is finished)."""
    with tempfile.TemporaryDirectory() as folder:
        path = os.path.join(folder, os.path.basename(rel))
        save_block(img, path, NAMESPACE)
        with open(path, "rb") as fh:
            return fh.read()
