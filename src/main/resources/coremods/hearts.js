var ASM = Java.type("net.minecraftforge.coremod.api.ASMAPI");
var Opcodes = Java.type("org.objectweb.asm.Opcodes");
var VarInsn = Java.type("org.objectweb.asm.tree.VarInsnNode");
var Insn = Java.type("org.objectweb.asm.tree.InsnNode");
var JumpInsn = Java.type("org.objectweb.asm.tree.JumpInsnNode");
var Label = Java.type("org.objectweb.asm.tree.LabelNode");
var InsnList = Java.type("org.objectweb.asm.tree.InsnList");
var MethodType = ASM.MethodType;
var manager = "net/shaklah/curseslegacy/hearts/HeartManager";
var player = "Lnet/minecraft/world/entity/player/Player;";
var living = "Lnet/minecraft/world/entity/LivingEntity;";
var source = "Lnet/minecraft/world/damagesource/DamageSource;";

function hook(owner, name, descriptor) {
    return ASM.buildMethodCall(owner, name, descriptor, MethodType.STATIC);
}

function requireCall(method, kind, owner, name, descriptor) {
    var call = ASM.findFirstMethodCall(method, kind, owner, name, descriptor);
    if (call == null) {
        throw new Error("Missing " + name + " in " + method.name);
    }
    return call;
}

function bypassAbsorption(method, owner) {
    var rules = "net/shaklah/curseslegacy/hearts/HeartDamageRules";
    var absorption = requireCall(method, MethodType.VIRTUAL, owner, ASM.mapMethod("m_6103_"), "()F");
    var adjustment = new InsnList();
    adjustment.add(new VarInsn(Opcodes.ALOAD, 1));
    adjustment.add(hook(rules, "absorptionForDamage", "(F" + source + ")F"));
    method.instructions.insert(absorption, adjustment);
    method.maxStack += 1;
}

function initializeCoreMod() {
    return {
        "playerDamage": {
            "target": {
                "type": "METHOD",
                "class": "net.minecraft.world.entity.player.Player",
                "methodName": ASM.mapMethod("m_6475_"),
                "methodDesc": "(" + source + "F)V"
            },
            "transformer": function(method) {
                bypassAbsorption(method, "net/minecraft/world/entity/player/Player");
                // Consume reserves only after all Forge damage listeners have run.
                var damage = requireCall(method, MethodType.STATIC, "net/minecraftforge/common/ForgeHooks",
                    "onLivingDamage", "(" + living + source + "F)F");
                var extra = new InsnList();
                extra.add(new VarInsn(Opcodes.ALOAD, 0));
                extra.add(new VarInsn(Opcodes.ALOAD, 1));
                extra.add(hook(manager, "absorbDamage", "(F" + player + source + ")F"));
                method.instructions.insert(damage, extra);

                var set = requireCall(method, MethodType.VIRTUAL, "net/minecraft/world/entity/player/Player",
                    ASM.mapMethod("m_21153_"), "(F)V");
                // Keep Player.setHealth available to other mods' damage observers.
                var adjustment = new InsnList();
                adjustment.add(new VarInsn(Opcodes.ALOAD, 0));
                adjustment.add(new VarInsn(Opcodes.ALOAD, 1));
                adjustment.add(hook(manager, "healthAfterDamage", "(F" + player + source + ")F"));
                method.instructions.insertBefore(set, adjustment);
                method.maxStack += 2;
                return method;
            }
        },
        "livingAbsorption": {
            "target": {
                "type": "METHOD",
                "class": "net.minecraft.world.entity.LivingEntity",
                "methodName": ASM.mapMethod("m_6475_"),
                "methodDesc": "(" + source + "F)V"
            },
            "transformer": function(method) {
                var owner = "net/minecraft/world/entity/LivingEntity";
                bypassAbsorption(method, owner);
                // LivingEntity also subtracts the final health damage from absorption.
                var calls = method.instructions.toArray();
                for (var i = calls.length - 1; i >= 0; i--) {
                    var call = calls[i];
                    if (call.name == ASM.mapMethod("m_7911_") && call.owner == owner && call.desc == "(F)V") {
                        var keep = new InsnList();
                        keep.add(new VarInsn(Opcodes.ALOAD, 0));
                        keep.add(new VarInsn(Opcodes.ALOAD, 1));
                        keep.add(hook("net/shaklah/curseslegacy/hearts/HeartDamageRules",
                            "remainingAbsorption", "(F" + living + source + ")F"));
                        method.instructions.insertBefore(call, keep);
                        method.maxStack += 2;
                        return method;
                    }
                }
                throw new Error("Missing absorption update");
            }
        },
        "poisonSource": {
            "target": {
                "type": "METHOD",
                "class": "net.minecraft.world.effect.MobEffect",
                "methodName": ASM.mapMethod("m_6742_"),
                "methodDesc": "(" + living + "I)V"
            },
            "transformer": function(method) {
                var instructions = method.instructions.toArray();
                var count = 0;
                for (var i = 0; i < instructions.length; i++) {
                    var call = instructions[i];
                    if (call.getOpcode() == Opcodes.INVOKEVIRTUAL && call.name == ASM.mapMethod("m_6469_")
                            && call.desc == "(" + source + "F)Z") {
                        // Keep LivingEntity.hurt available to redirects from other mods.
                        var mark = new InsnList();
                        mark.add(new Insn(Opcodes.SWAP));
                        mark.add(new VarInsn(Opcodes.ALOAD, 0));
                        mark.add(new VarInsn(Opcodes.ALOAD, 1));
                        mark.add(hook("net/shaklah/curseslegacy/hearts/HeartDamageRules",
                            "effectSource", "(" + source + "Lnet/minecraft/world/effect/MobEffect;" + living + ")" + source));
                        mark.add(new Insn(Opcodes.SWAP));
                        method.instructions.insertBefore(call, mark);
                        count++;
                    }
                }
                if (count == 0) {
                    throw new Error("Missing effect damage calls");
                }
                method.maxStack += 2;
                return method;
            }
        },
        "chestExhaustion": {
            target: {
                type: "METHOD",
                class: "net.minecraft.world.entity.player.Player",
                methodName: ASM.mapMethod("m_36399_"),
                methodDesc: "(F)V"
            },
            transformer: function(method) {
                var call = requireCall(method, MethodType.VIRTUAL, "net/minecraft/world/food/FoodData",
                    ASM.mapMethod("m_38703_"), "(F)V");
                var extra = new InsnList();
                extra.add(new VarInsn(Opcodes.ALOAD, 0));
                extra.add(hook("net/shaklah/curseslegacy/procedures/ArmorPenaltyProcedure",
                    "exhaustion", "(F" + player + ")F"));
                method.instructions.insertBefore(call, extra);
                method.maxStack++;
                return method;
            }
        },
        "chestRegeneration": {
            target: {
                type: "METHOD",
                class: "net.minecraft.world.food.FoodData",
                methodName: ASM.mapMethod("m_38710_"),
                methodDesc: "(" + player + ")V"
            },
            transformer: function(method) {
                var calls = method.instructions.toArray();
                var count = 0;
                for (var i = 0; i < calls.length; i++) {
                    if (calls[i].name == ASM.mapMethod("m_36325_") && calls[i].desc == "()Z") {
                        method.instructions.set(calls[i], hook(manager, "canRegenerate", "(" + player + ")Z"));
                        count++;
                    }
                }
                if (!count) throw new Error("Missing food regeneration checks");
                return method;
            }
        },
        "instantHealing": {
            target: {
                type: "METHOD",
                class: "net.minecraft.world.effect.MobEffect",
                methodName: ASM.mapMethod("m_19461_"),
                methodDesc: "(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/Entity;" + living + "ID)V"
            },
            transformer: function(method) {
                var heal = requireCall(method, MethodType.VIRTUAL, "net/minecraft/world/entity/LivingEntity",
                    ASM.mapMethod("m_5634_"), "(F)V");
                var extra = new InsnList();
                extra.add(new VarInsn(Opcodes.ALOAD, 0));
                extra.add(new VarInsn(Opcodes.ALOAD, 1));
                method.instructions.insertBefore(heal, extra);
                method.instructions.set(heal, hook(manager, "instantHeal", "(" + living +
                    "FLnet/minecraft/world/effect/MobEffect;Lnet/minecraft/world/entity/Entity;)V"));
                method.maxStack += 2;
                return method;
            }
        },
        "healing": {
            "target": {
                "type": "METHOD",
                "class": "net.minecraft.world.entity.LivingEntity",
                "methodName": ASM.mapMethod("m_5634_"),
                "methodDesc": "(F)V"
            },
            "transformer": function(method) {
                var add = ASM.findFirstInstruction(method, Opcodes.FADD);
                if (add == null) {
                    throw new Error("Missing healing addition");
                }
                method.instructions.insertBefore(add, new VarInsn(Opcodes.ALOAD, 0));
                method.instructions.set(add, hook(manager, "healedHealth", "(FF" + living + ")F"));
                return method;
            }
        },
        "heartPositions": {
            target: {
                type: "METHOD",
                class: "net.minecraft.client.gui.Gui",
                methodName: ASM.mapMethod("m_168688_"),
                methodDesc: "(Lnet/minecraft/client/gui/GuiGraphics;" + player + "IIIIFIIIZ)V"
            },
            transformer: function(method) {
                var layout = "net/shaklah/curseslegacy/client/HeartLayout";
                var container = requireCall(method, MethodType.VIRTUAL, "net/minecraft/client/gui/Gui",
                    ASM.mapMethod("m_280593_"), "(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/gui/Gui$HeartType;IIIZZ)V");
                var y = container.getPrevious().getPrevious().getPrevious().getPrevious();
                if (y.getOpcode() != Opcodes.ILOAD) {
                    ASM.log("WARN", "Unable to capture Minecraft heart positions.");
                    return method;
                }
                var start = new InsnList();
                for (var index = 3; index <= 6; index++) {
                    start.add(new VarInsn(Opcodes.ILOAD, index));
                }
                start.add(new VarInsn(Opcodes.FLOAD, 7));
                start.add(new VarInsn(Opcodes.ILOAD, 8));
                start.add(new VarInsn(Opcodes.ILOAD, 10));
                start.add(hook(layout, "begin", "(IIIIFII)V"));
                method.instructions.insert(start);
                var position = new InsnList();
                position.add(new VarInsn(Opcodes.ILOAD, y["var"]));
                position.add(hook(layout, "recordY", "(I)V"));
                var startDraw = container;
                for (var n = 0; n < 8; n++) startDraw = startDraw.getPrevious();
                var skip = new Label();
                var guard = new InsnList();
                guard.add(hook(layout, "drawContainer", "()Z"));
                guard.add(new JumpInsn(Opcodes.IFEQ, skip));
                method.instructions.insertBefore(startDraw, guard);
                position.insert(skip);
                method.instructions.insert(container, position);
                return method;
            }
        },
        "playerHealthHud": {
            "target": {
                "type": "METHOD",
                "class": "net.minecraftforge.client.gui.overlay.ForgeGui",
                "methodName": "renderHealth",
                "methodDesc": "(IILnet/minecraft/client/gui/GuiGraphics;)V"
            },
            "transformer": function(method) {
                var health = requireCall(method, MethodType.VIRTUAL, "net/minecraft/world/entity/player/Player",
                    ASM.mapMethod("m_21223_"), "()F");
                var overlay = "net/shaklah/curseslegacy/client/HeartHudOverlay";
                var receiver = health.getPrevious();
                if (receiver.getOpcode() != Opcodes.ALOAD) {
                    throw new Error("Missing HUD player variable");
                }
                method.instructions.insert(health, hook(overlay, "displayedHealth", "(F)F"));

                // The old health value also draws a flashing red half-heart.
                var instructions = method.instructions.toArray();
                var displayHealth = ASM.mapField("f_92974_");
                for (var i = 0; i < instructions.length; i++) {
                    var field = instructions[i];
                    if (field.getOpcode() == Opcodes.GETFIELD && field.name == displayHealth) {
                        var filter = new InsnList();
                        filter.add(new VarInsn(Opcodes.ALOAD, receiver["var"]));
                        filter.add(hook(overlay, "previousHealth", "(I" + player + ")I"));
                        method.instructions.insert(field, filter);
                        return method;
                    }
                }
                throw new Error("Missing HUD health history");
            }
        }
    };
}
