var ASM = Java.type("net.minecraftforge.coremod.api.ASMAPI");
var Opcodes = Java.type("org.objectweb.asm.Opcodes");
var InsnList = Java.type("org.objectweb.asm.tree.InsnList");
var Insn = Java.type("org.objectweb.asm.tree.InsnNode");
var VarInsn = Java.type("org.objectweb.asm.tree.VarInsnNode");
var Jump = Java.type("org.objectweb.asm.tree.JumpInsnNode");
var Label = Java.type("org.objectweb.asm.tree.LabelNode");
var Frame = Java.type("org.objectweb.asm.tree.FrameNode");

function initializeCoreMod() {
    var menu = "net.minecraft.world.inventory.AbstractContainerMenu";
    var click = "Lnet/minecraft/world/inventory/ClickType;Lnet/minecraft/world/entity/player/Player;";
    return {
        "equipmentDrop": {
            "target": {
                "type": "METHOD",
                "class": menu,
                "methodName": ASM.mapMethod("m_150430_"),
                "methodDesc": "(II" + click + ")V"
            },
            "transformer": function(method) {
                // Reject the click before the menu removes the stack from the slot or cursor.
                var proceed = new Label();
                var guard = new InsnList();
                guard.add(new VarInsn(Opcodes.ALOAD, 0));
                guard.add(new VarInsn(Opcodes.ILOAD, 1));
                guard.add(new VarInsn(Opcodes.ALOAD, 3));
                guard.add(new VarInsn(Opcodes.ALOAD, 4));
                guard.add(ASM.buildMethodCall("net/shaklah/curseslegacy/procedures/CursedEquipmentEvents",
                    "blocksDrop", "(Lnet/minecraft/world/inventory/AbstractContainerMenu;I" + click + ")Z",
                    ASM.MethodType.STATIC));
                guard.add(new Jump(Opcodes.IFEQ, proceed));
                guard.add(new Insn(Opcodes.RETURN));
                guard.add(proceed);
                guard.add(new Frame(Opcodes.F_SAME, 0, null, 0, null));
                method.instructions.insert(guard);
                return method;
            }
        }
    };
}
