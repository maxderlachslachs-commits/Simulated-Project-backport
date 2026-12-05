package dev.ryanhcode.sable.forge.mixinterface.compatibility.create;


public interface StickerBlockEntityExtension {

    void sable$removeConstraint();

    void sable$tickConstraint();

    /**
     * Added upstream in 2.0.5 ("Fix stickers incorrectly retaining their constraint data when saved to
     * Create contraptions"). 1.20.1: saveWithFullMetadata takes no HolderLookup.Provider, so neither does this.
     */
    void sable$saveToContraption();
}
