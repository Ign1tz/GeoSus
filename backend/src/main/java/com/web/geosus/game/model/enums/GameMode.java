package com.web.geosus.game.model.enums;

public enum GameMode {
    HIDDEN_ROLES, // nobody knows his role, imposter sees other image
    BLIND_IMPOSTER, // everybody knows their role, imposter sees no image
    BLURRED; // everybody knows their role and sees the same image, only the imposter's is blurred (frontend)

    // nobody knows their role until voting is over
    public boolean hidesRoles() {
        return this == HIDDEN_ROLES;
    }

    // imposter gets a different image from Mapillary
    public boolean usesImposterImage() {
        return this == HIDDEN_ROLES;
    }
}
