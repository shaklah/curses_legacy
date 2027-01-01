var ASM = Java.type("net.minecraftforge.coremod.api.ASMAPI");
var Opcodes = Java.type("org.objectweb.asm.Opcodes");
var VarInsn = Java.type("org.objectweb.asm.tree.VarInsnNode");
var InsnList = Java.type("org.objectweb.asm.tree.InsnList");
var handler = "squeek/appleskin/client/HUDOverlayHandler";
var minecraft = "Lnet/minecraft/client/Minecraft;";
var graphics = "Lnet/minecraft/client/gui/GuiGraphics;";

function findMethod(node, name, descriptor) {
    for (var i = 0; i < node.methods.size(); i++) {
        var method = node.methods.get(i);
        if (method.name == name && method.desc == descriptor && (method.access & Opcodes.ACC_STATIC) != 0) {
            return method;
        }
    }
    return null;
}

function initializeCoreMod() {
    return {
        "healthPrediction": {
            target: {type: "CLASS", name: handler.replace(/\//g, ".")},
            transformer: function(node) {
                var draw = findMethod(node, "drawHealthOverlay", "(FF" + minecraft + graphics + "IIF)V");
                if (draw == null) {
                    ASM.log("WARN", "AppleSkin health overlay changed. Skipping health preview integration.");
                    return node;
                }
                var preview = new InsnList();
                preview.add(new VarInsn(Opcodes.FLOAD, 0));
                preview.add(new VarInsn(Opcodes.FLOAD, 1));
                preview.add(new VarInsn(Opcodes.FLOAD, 6));
                preview.add(ASM.buildMethodCall("net/shaklah/curseslegacy/client/AppleSkinCompat",
                    "onHealthPreview", "(FFF)V", ASM.MethodType.STATIC));
                preview.add(new VarInsn(Opcodes.FLOAD, 0));
                preview.add(new VarInsn(Opcodes.FLOAD, 1));
                preview.add(ASM.buildMethodCall("net/shaklah/curseslegacy/client/AppleSkinCompat",
                    "foodHealth", "(FF)F", ASM.MethodType.STATIC));
                preview.add(new VarInsn(Opcodes.FSTORE, 1));
                draw.instructions.insert(preview);
                return node;
            }
        }
    };
}
