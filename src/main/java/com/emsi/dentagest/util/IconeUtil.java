package com.emsi.dentagest.util;

import java.awt.Color;
import javax.swing.Icon;

import org.kordamp.ikonli.fontawesome5.FontAwesomeSolid;
import org.kordamp.ikonli.swing.FontIcon;

public class IconeUtil {

    public static Icon creer(FontAwesomeSolid icone, Color couleur, int taille) {
        FontIcon icon = FontIcon.of(icone, taille);
        icon.setIconColor(couleur);
        return icon;
    }
}