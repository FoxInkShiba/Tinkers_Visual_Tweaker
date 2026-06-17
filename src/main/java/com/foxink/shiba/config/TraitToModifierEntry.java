package com.foxink.shiba.config;

import java.util.ArrayList;
import java.util.List;

public class TraitToModifierEntry {
    public String traitId;
    public String modifierId;
    public int maxLevel = 1;
    public int requiredModifiers = 1;
    public List<String> recipes = new ArrayList<>();
}