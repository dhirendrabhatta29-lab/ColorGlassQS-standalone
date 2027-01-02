import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Enumeration;
import java.util.HashSet;
import java.util.Set;
import java.util.TreeSet;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.FrameNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

/** Applies only the requested feature removals to build copies of retained runtime classes. */
public final class RemoveGlassFoldersAndDynamicIsland {
    private static boolean shadeTouchPatched;
    private static final String OLD_APP_ID = "io.github.aureliomo.glassui";
    private static final String NEW_APP_ID = "com.android.glassui.qs";
    private static final String OLD_REPOSITORY = "AurelioMo/glass-ui";
    private static final String NEW_REPOSITORY = "dhirendrabhatta29-lab/ColorGlassUI-work";
    private static final String CHAIN = "io/github/libxposed/api/XposedInterface$Chain";
    private static final String CHAIN_DESC = "(L" + CHAIN + ";)Ljava/lang/Object;";
    private static final String FEATURE_CATALOG = "dev/colorcc/app/FeatureCatalog";
    private static final String[] TARGETS = {
            "dev/colorcc/unified/Start.class",
            "dev/colorcc/Panel.class"
    };

    private RemoveGlassFoldersAndDynamicIsland() {
    }

    private static byte[] patch(String entry, byte[] bytes) throws Exception {
        ClassNode type = new ClassNode();
        new ClassReader(bytes).accept(type, 0);
        boolean changed = false;

        // Keep private broadcasts, provider lookups and self-package resource lookups
        // working after the app ID migration in retained compiled classes.
        for (MethodNode method : type.methods) {
            for (var instruction = method.instructions.getFirst(); instruction != null;
                 instruction = instruction.getNext()) {
                if (instruction instanceof LdcInsnNode constant && constant.cst instanceof String value) {
                    String migrated = migrateString(value);
                    if (!migrated.equals(value)) {
                        constant.cst = migrated;
                        changed = true;
                    }
                }
            }
        }
        for (FieldNode field : type.fields) {
            if (field.value instanceof String value) {
                String migrated = migrateString(value);
                if (!migrated.equals(value)) {
                    field.value = migrated;
                    changed = true;
                }
            }
        }

        if (entry.equals("dev/colorcc/unified/Start.class")) {
            int removedCalls = 0;
            for (MethodNode method : type.methods) {
                for (var instruction = method.instructions.getFirst(); instruction != null; ) {
                    var next = instruction.getNext();
                    if (instruction instanceof MethodInsnNode call
                            && call.owner.equals("dev/colorcc/unified/DynamicIsland")
                            && call.name.equals("start")) {
                        InsnList discardArguments = new InsnList();
                        discardArguments.add(new InsnNode(Opcodes.POP));
                        discardArguments.add(new InsnNode(Opcodes.POP));
                        discardArguments.add(new InsnNode(Opcodes.POP));
                        method.instructions.insertBefore(instruction, discardArguments);
                        method.instructions.remove(instruction);
                        removedCalls++;
                    }
                    instruction = next;
                }
            }
            // Start.java is compiled cleanly from rebuilt/ without DynamicIsland.
            changed = true;
            int removedUnlockHooks = 0;
            for (MethodNode method : type.methods) {
                for (var instruction = method.instructions.getFirst(); instruction != null; ) {
                    var next = instruction.getNext();
                    if (instruction instanceof MethodInsnNode call
                            && call.getOpcode() == Opcodes.INVOKESTATIC
                            && call.desc.equals("(Lio/github/libxposed/api/XposedInterface;Ljava/lang/ClassLoader;)V")
                            && ((call.owner.equals("dev/colorcc/unified/LivingClock") && call.name.equals("install"))
                            || (call.owner.equals("dev/colorcc/unified/LivingClockOrigin") && call.name.equals("install")))) {
                        InsnList discardArguments = new InsnList();
                        discardArguments.add(new InsnNode(Opcodes.POP));
                        discardArguments.add(new InsnNode(Opcodes.POP));
                        method.instructions.insertBefore(instruction, discardArguments);
                        method.instructions.remove(instruction);
                        removedUnlockHooks++;
                    }
                    instruction = next;
                }
            }
            if (removedUnlockHooks != 0 && removedUnlockHooks != 2) {
                throw new IllegalStateException("Expected 0 or 2 unlock hooks; found " + removedUnlockHooks);
            }
            changed = true;
        } else if (entry.equals("dev/colorcc/Panel$Bound.class")) {
            MethodNode deliver = find(type, "deliver", "(Ljava/lang/Object;)V");
            LabelNode continueDeliver = new LabelNode();
            InsnList holdGuard = new InsnList();
            holdGuard.add(new VarInsnNode(Opcodes.ALOAD, 0));
            holdGuard.add(new VarInsnNode(Opcodes.ALOAD, 1));
            holdGuard.add(new MethodInsnNode(Opcodes.INVOKESTATIC,
                    "dev/colorcc/HeaderLayoutHelper", "holdTileDuringOpen",
                    "(Ljava/lang/Object;Ljava/lang/Object;)Z", false));
            holdGuard.add(new JumpInsnNode(Opcodes.IFEQ, continueDeliver));
            holdGuard.add(new InsnNode(Opcodes.RETURN));
            holdGuard.add(continueDeliver);
            deliver.instructions.insert(holdGuard);
            changed = true;
        } else if (entry.equals("dev/colorcc/Panel$Card.class")) {
            boolean hasDispatch = false;
            for (MethodNode m : type.methods) {
                if ("dispatchTouchEvent".equals(m.name) && "(Landroid/view/MotionEvent;)Z".equals(m.desc)) {
                    hasDispatch = true;
                    InsnList rec = new InsnList();
                    rec.add(new VarInsnNode(Opcodes.ALOAD, 0));
                    rec.add(new VarInsnNode(Opcodes.ALOAD, 1));
                    rec.add(new MethodInsnNode(Opcodes.INVOKESTATIC,
                            "dev/colorcc/WideTileTextPopup", "recordTouch",
                            "(Landroid/view/View;Landroid/view/MotionEvent;)V", false));
                    m.instructions.insert(rec);
                    break;
                }
            }
            if (!hasDispatch) {
                MethodNode dt = new MethodNode(Opcodes.ACC_PUBLIC, "dispatchTouchEvent",
                        "(Landroid/view/MotionEvent;)Z", null, null);
                dt.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
                dt.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
                dt.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC,
                        "dev/colorcc/WideTileTextPopup", "recordTouch",
                        "(Landroid/view/View;Landroid/view/MotionEvent;)V", false));
                dt.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
                dt.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
                dt.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL,
                        "android/widget/LinearLayout", "dispatchTouchEvent",
                        "(Landroid/view/MotionEvent;)Z", false));
                dt.instructions.add(new InsnNode(Opcodes.IRETURN));
                dt.maxStack = 2;
                dt.maxLocals = 2;
                type.methods.add(dt);
            }
            changed = true;
        } else if (entry.equals("dev/colorcc/Logic.class")) {
            MethodNode limits = find(type, "limits", "(C)[I");
            limits.instructions.clear();
            limits.instructions.add(new VarInsnNode(Opcodes.ILOAD, 0));
            limits.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "dev/colorcc/FreeformLayoutHelper", "limits", "(C)[I", false));
            limits.instructions.add(new InsnNode(Opcodes.ARETURN));
            limits.maxStack = 1; limits.maxLocals = 1; changed = true;
        } else if (entry.equals("dev/colorcc/Panel$Blocks.class")) {
            String outer = findOuterField(type, "Ldev/colorcc/Panel;");
            MethodNode arrange = find(type, "arrange", "(Ljava/lang/String;)V");
            for (var ins = arrange.instructions.getFirst(); ins != null; ins = ins.getNext()) {
                if (ins.getOpcode() == Opcodes.RETURN) {
                    InsnList h = new InsnList();
                    h.add(new VarInsnNode(Opcodes.ALOAD, 0));
                    h.add(new FieldInsnNode(Opcodes.GETFIELD, type.name, outer, "Ldev/colorcc/Panel;"));
                    h.add(new VarInsnNode(Opcodes.ALOAD, 0));
                    h.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "dev/colorcc/FreeformLayoutHelper", "splitLandscapePanes", "(Ldev/colorcc/Panel;Landroid/view/ViewGroup;)V", false));
                    arrange.instructions.insertBefore(ins, h);
                }
            }
            MethodNode blocksLayout = find(type, "onLayout", "(ZIIII)V");
            for (var ins = blocksLayout.instructions.getFirst(); ins != null; ins = ins.getNext()) {
                if (ins.getOpcode() == Opcodes.RETURN) {
                    InsnList sq = new InsnList();
                    sq.add(new VarInsnNode(Opcodes.ALOAD, 0));
                    sq.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "dev/colorcc/FreeformLayoutHelper", "squareBlocksDiscs", "(Landroid/view/ViewGroup;)V", false));
                    blocksLayout.instructions.insertBefore(ins, sq);
                }
            }
            changed = true;
        } else if (entry.equals("dev/colorcc/Panel$Pager.class")) {
            String outer = findOuterField(type, "Ldev/colorcc/Panel;");
            MethodNode setTiles = find(type, "setTiles", "(Ljava/util/List;I)V");
            InsnList entryHook = new InsnList();
            entryHook.add(new VarInsnNode(Opcodes.ALOAD, 1));
            entryHook.add(new VarInsnNode(Opcodes.ILOAD, 2));
            entryHook.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "dev/colorcc/FreeformLayoutHelper", "rememberPagerArgs", "(Ljava/util/List;I)V", false));
            setTiles.instructions.insert(entryHook);
            for (var ins = setTiles.instructions.getFirst(); ins != null; ins = ins.getNext()) {
                if (ins.getOpcode() == Opcodes.RETURN) {
                    InsnList retHook = new InsnList();
                    retHook.add(new VarInsnNode(Opcodes.ALOAD, 0));
                    retHook.add(new FieldInsnNode(Opcodes.GETFIELD, type.name, outer, "Ldev/colorcc/Panel;"));
                    retHook.add(new VarInsnNode(Opcodes.ALOAD, 0));
                    retHook.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "dev/colorcc/FreeformLayoutHelper", "rebuildPagerIfCustom", "(Ldev/colorcc/Panel;Landroid/view/ViewGroup;)V", false));
                    setTiles.instructions.insertBefore(ins, retHook);
                }
            }
            changed = true;
        } else if (entry.equals("dev/colorcc/Panel$TileGrid.class")) {
            MethodNode sz = find(type, "size", "()V");
            for (var ins = sz.instructions.getFirst(); ins != null; ins = ins.getNext()) {
                if (ins.getOpcode() == Opcodes.RETURN) {
                    InsnList pre = new InsnList();
                    pre.add(new VarInsnNode(Opcodes.ALOAD, 0));
                    pre.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "dev/colorcc/FreeformLayoutHelper", "applyChosenGridSizes", "(Landroid/view/ViewGroup;)V", false));
                    sz.instructions.insertBefore(ins, pre);
                }
            }
            changed = true;
        } else if (entry.equals("dev/colorcc/Panel$Editor.class")) {
            String outer = findOuterField(type, "Ldev/colorcc/Panel;");
            MethodNode dte = find(type, "dispatchTouchEvent", "(Landroid/view/MotionEvent;)Z");
            InsnList touchHook = new InsnList();
            touchHook.add(new VarInsnNode(Opcodes.ALOAD, 1));
            touchHook.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "dev/colorcc/FreeformLayoutHelper", "recordEditorTouch", "(Landroid/view/MotionEvent;)V", false));
            dte.instructions.insert(touchHook);
            MethodNode open = find(type, "open", "()V");
            InsnList pre = new InsnList();
            pre.add(new VarInsnNode(Opcodes.ALOAD, 0));
            pre.add(new FieldInsnNode(Opcodes.GETFIELD, type.name, outer, "Ldev/colorcc/Panel;"));
            pre.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "dev/colorcc/FreeformLayoutHelper", "beforeEditorOpen", "(Ldev/colorcc/Panel;)V", false));
            open.instructions.insert(pre);
            for (var ins = open.instructions.getFirst(); ins != null; ins = ins.getNext()) {
                if (ins.getOpcode() == Opcodes.RETURN) {
                    InsnList post = new InsnList();
                    post.add(new VarInsnNode(Opcodes.ALOAD, 0));
                    post.add(new FieldInsnNode(Opcodes.GETFIELD, type.name, outer, "Ldev/colorcc/Panel;"));
                    post.add(new VarInsnNode(Opcodes.ALOAD, 0));
                    post.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "dev/colorcc/FreeformLayoutHelper", "afterEditorOpen", "(Ldev/colorcc/Panel;Landroid/view/ViewGroup;)V", false));
                    open.instructions.insertBefore(ins, post);
                }
            }

            MethodNode edLayout = find(type, "onMeasure", "(II)V");
            for (var ins = edLayout.instructions.getFirst(); ins != null; ins = ins.getNext()) {
                if (ins instanceof MethodInsnNode m && m.getOpcode() == Opcodes.INVOKESPECIAL && "onMeasure".equals(m.name)) {
                    InsnList lay = new InsnList();
                    lay.add(new VarInsnNode(Opcodes.ALOAD, 0));
                    lay.add(new FieldInsnNode(Opcodes.GETFIELD, type.name, outer, "Ldev/colorcc/Panel;"));
                    lay.add(new VarInsnNode(Opcodes.ALOAD, 0));
                    lay.add(new VarInsnNode(Opcodes.ILOAD, 1));
                    lay.add(new VarInsnNode(Opcodes.ILOAD, 2));
                    lay.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "dev/colorcc/FreeformLayoutHelper", "beforeEditorMeasure", "(Ldev/colorcc/Panel;Landroid/view/ViewGroup;II)V", false));
                    edLayout.instructions.insertBefore(ins, lay);
                    break;
                }
            }

            MethodNode closeL60 = find(type, "closeL60", "(Ljava/lang/String;)V");
            closeL60.instructions.clear();
            closeL60.tryCatchBlocks.clear();
            closeL60.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
            closeL60.instructions.add(new FieldInsnNode(Opcodes.GETFIELD, type.name, outer, "Ldev/colorcc/Panel;"));
            closeL60.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
            closeL60.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
            closeL60.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "dev/colorcc/FreeformLayoutHelper", "saveEditorProfile", "(Ldev/colorcc/Panel;Landroid/view/ViewGroup;Ljava/lang/String;)V", false));
            closeL60.instructions.add(new InsnNode(Opcodes.RETURN));
            closeL60.maxStack = 3; closeL60.maxLocals = 2;

            MethodNode close = find(type, "close", "(Z)V");
            InsnList preClose = new InsnList();
            preClose.add(new VarInsnNode(Opcodes.ILOAD, 1));
            preClose.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "dev/colorcc/FreeformLayoutHelper", "beforeEditorClose", "(Z)V", false));
            close.instructions.insert(preClose);
            for (var ins = close.instructions.getFirst(); ins != null; ins = ins.getNext()) {
                if (ins.getOpcode() == Opcodes.RETURN) {
                    InsnList postClose = new InsnList();
                    postClose.add(new VarInsnNode(Opcodes.ALOAD, 0));
                    postClose.add(new FieldInsnNode(Opcodes.GETFIELD, type.name, outer, "Ldev/colorcc/Panel;"));
                    postClose.add(new VarInsnNode(Opcodes.ALOAD, 0));
                    postClose.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "dev/colorcc/FreeformLayoutHelper", "afterEditorClose", "(Ldev/colorcc/Panel;Landroid/view/ViewGroup;)V", false));
                    close.instructions.insertBefore(ins, postClose);
                }
            }
            MethodNode ob = find(type, "overBlocks", "(F)Z");
            for (var ins = ob.instructions.getFirst(); ins != null; ins = ins.getNext()) {
                if (ins.getOpcode() == Opcodes.IRETURN) {
                    InsnList obHook = new InsnList();
                    obHook.add(new VarInsnNode(Opcodes.ALOAD, 0));
                    obHook.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "dev/colorcc/FreeformLayoutHelper", "filterOverBlocks", "(ZLandroid/view/ViewGroup;)Z", false));
                    ob.instructions.insertBefore(ins, obHook);
                }
            }
            changed = true;
        } else if (entry.equals("dev/colorcc/Panel$NotifChrome.class")) {
            for (MethodNode m : type.methods) {
                if ("layoutFor".equals(m.name) && "(IIFF)V".equals(m.desc)) {
                    org.objectweb.asm.tree.AbstractInsnNode lastRet = null;
                    for (var ins = m.instructions.getFirst(); ins != null; ins = ins.getNext()) {
                        if (ins.getOpcode() == Opcodes.RETURN) {
                            lastRet = ins;
                        }
                    }
                    if (lastRet != null) {
                        InsnList h = new InsnList();
                        h.add(new VarInsnNode(Opcodes.ALOAD, 0));
                        h.add(new MethodInsnNode(Opcodes.INVOKESTATIC,
                                "dev/colorcc/HeaderLayoutHelper", "applyStockNotifHeader",
                                "(Landroid/view/ViewGroup;)V", false));
                        m.instructions.insertBefore(lastRet, h);
                        changed = true;
                    }
                }
            }
        } else if (entry.equals("dev/colorcc/Panel$Sheet.class")) {
            for (MethodNode m : type.methods) {
                if ("open".equals(m.name) && "(Ljava/lang/Object;Landroid/view/View;)V".equals(m.desc)) {
                    for (var ins = m.instructions.getFirst(); ins != null; ins = ins.getNext()) {
                        if (ins.getOpcode() == Opcodes.RETURN) {
                            InsnList h = new InsnList();
                            h.add(new VarInsnNode(Opcodes.ALOAD, 0));
                            h.add(new VarInsnNode(Opcodes.ALOAD, 2));
                            h.add(new MethodInsnNode(Opcodes.INVOKESTATIC,
                                    "dev/colorcc/SheetPopupMotion", "onOpen",
                                    "(Landroid/view/View;Landroid/view/View;)V", false));
                            m.instructions.insertBefore(ins, h);
                        }
                    }
                    changed = true;
                } else if ("close".equals(m.name) && "()V".equals(m.desc)) {
                    for (var ins = m.instructions.getFirst(); ins != null; ins = ins.getNext()) {
                        if (ins.getOpcode() == Opcodes.RETURN) {
                            InsnList h = new InsnList();
                            h.add(new VarInsnNode(Opcodes.ALOAD, 0));
                            h.add(new MethodInsnNode(Opcodes.INVOKESTATIC,
                                    "dev/colorcc/SheetPopupMotion", "onClose",
                                    "(Landroid/view/View;)V", false));
                            m.instructions.insertBefore(ins, h);
                        }
                    }
                    changed = true;
                } else if ("onTorch".equals(m.name) && "(F)V".equals(m.desc)) {
                    m.instructions.clear();
                    m.tryCatchBlocks.clear();
                    m.localVariables = null;
                    m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
                    m.instructions.add(new VarInsnNode(Opcodes.FLOAD, 1));
                    m.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC,
                            "dev/colorcc/SheetPopupMotion", "onTorch",
                            "(Landroid/view/View;F)V", false));
                    m.instructions.add(new InsnNode(Opcodes.RETURN));
                    m.maxStack = 2;
                    m.maxLocals = 2;
                    changed = true;
                }
            }
        } else if (entry.equals("dev/colorcc/Panel$Disc.class")) {
            for (MethodNode m : type.methods) {
                if ("animateIcon".equals(m.name) && "(Ljava/lang/Object;)Z".equals(m.desc)) {
                    m.instructions.clear();
                    m.tryCatchBlocks.clear();
                    m.localVariables = null;
                    m.instructions.add(new InsnNode(Opcodes.ICONST_0));
                    m.instructions.add(new InsnNode(Opcodes.IRETURN));
                    m.maxStack = 1;
                    m.maxLocals = 2;
                    changed = true;
                }
            }
        } else if (entry.equals("dev/colorcc/unified/WidgetGlass.class")) {
            int bypassedHooks = 0;
            for (MethodNode method : type.methods) {
                if ((method.name.equals("lambda$install$2") || method.name.equals("lambda$install$3"))
                        && method.desc.equals(CHAIN_DESC)) {
                    method.instructions.clear();
                    method.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
                    method.instructions.add(new MethodInsnNode(
                            Opcodes.INVOKEINTERFACE, CHAIN, "proceed", "()Ljava/lang/Object;", true));
                    method.instructions.add(new InsnNode(Opcodes.ARETURN));
                    method.maxStack = 1;
                    method.maxLocals = 1;
                    bypassedHooks++;
                }
            }
            if (bypassedHooks != 2) {
                throw new IllegalStateException("Expected two folder glass hooks; found " + bypassedHooks);
            }
            changed = true;
        } else if (entry.equals("dev/colorcc/app/Strings.class")) {
            MethodNode translate = find(type, "t", "(Ljava/lang/String;)Ljava/lang/String;");
            LabelNode proceed = new LabelNode();
            InsnList guard = new InsnList();
            guard.add(new VarInsnNode(Opcodes.ALOAD, 0));
            guard.add(new MethodInsnNode(Opcodes.INVOKESTATIC, FEATURE_CATALOG, "isRemovedResource",
                    "(Ljava/lang/String;)Z", false));
            guard.add(new JumpInsnNode(Opcodes.IFEQ, proceed));
            guard.add(new org.objectweb.asm.tree.LdcInsnNode(""));
            guard.add(new InsnNode(Opcodes.ARETURN));
            guard.add(proceed);
            guard.add(new FrameNode(Opcodes.F_SAME, 0, null, 0, null));
            translate.instructions.insert(guard);
            changed = true;
        } else if (entry.equals("dev/colorcc/app/GlassKit.class")) {
            MethodNode tile = find(type, "tile",
                    "(Landroid/widget/LinearLayout;Ldev/colorcc/app/Glyphs$Kind;Ljava/lang/String;"
                            + "Ldev/colorcc/app/GlassKit$BoolGet;Ldev/colorcc/app/GlassKit$BoolSet;)Landroid/view/View;");
            LabelNode checkKind = new LabelNode();
            LabelNode proceedTile = new LabelNode();
            InsnList tileGuard = new InsnList();
            tileGuard.add(new VarInsnNode(Opcodes.ALOAD, 3));
            tileGuard.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, "java/lang/String", "isEmpty", "()Z", false));
            tileGuard.add(new JumpInsnNode(Opcodes.IFEQ, checkKind));
            tileGuard.add(new InsnNode(Opcodes.ACONST_NULL));
            tileGuard.add(new InsnNode(Opcodes.ARETURN));
            tileGuard.add(checkKind);
            tileGuard.add(new FrameNode(Opcodes.F_SAME, 0, null, 0, null));
            tileGuard.add(new VarInsnNode(Opcodes.ALOAD, 2));
            tileGuard.add(new FieldInsnNode(Opcodes.GETSTATIC, "dev/colorcc/app/Glyphs$Kind", "ISLAND",
                    "Ldev/colorcc/app/Glyphs$Kind;"));
            tileGuard.add(new JumpInsnNode(Opcodes.IF_ACMPNE, proceedTile));
            tileGuard.add(new InsnNode(Opcodes.ACONST_NULL));
            tileGuard.add(new InsnNode(Opcodes.ARETURN));
            tileGuard.add(proceedTile);
            tileGuard.add(new FrameNode(Opcodes.F_SAME, 0, null, 0, null));
            tile.instructions.insert(tileGuard);

            MethodNode toggle = find(type, "toggle",
                    "(Landroid/widget/LinearLayout;Ljava/lang/String;Ljava/lang/String;"
                            + "Ldev/colorcc/app/GlassKit$BoolGet;Ldev/colorcc/app/GlassKit$BoolSet;)Landroid/widget/LinearLayout;");
            LabelNode proceedToggle = new LabelNode();
            InsnList toggleGuard = new InsnList();
            toggleGuard.add(new VarInsnNode(Opcodes.ALOAD, 2));
            toggleGuard.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, "java/lang/String", "isEmpty", "()Z", false));
            toggleGuard.add(new JumpInsnNode(Opcodes.IFEQ, proceedToggle));
            toggleGuard.add(new InsnNode(Opcodes.ACONST_NULL));
            toggleGuard.add(new InsnNode(Opcodes.ARETURN));
            toggleGuard.add(proceedToggle);
            toggleGuard.add(new FrameNode(Opcodes.F_SAME, 0, null, 0, null));
            toggle.instructions.insert(toggleGuard);

            MethodNode action = find(type, "action",
                    "(Landroid/widget/LinearLayout;Ljava/lang/String;Ljava/lang/String;Ljava/lang/Runnable;)"
                            + "Landroid/widget/LinearLayout;");
            int glassButtons = 0;
            for (var instruction = action.instructions.getFirst(); instruction != null;
                 instruction = instruction.getNext()) {
                if (instruction instanceof MethodInsnNode call && call.owner.equals("dev/colorcc/app/GlassKit")
                        && call.name.equals("ripple") && call.desc.equals("(Landroid/view/View;)V")) {
                    InsnList applyGlass = new InsnList();
                    applyGlass.add(new VarInsnNode(Opcodes.ALOAD, 1));
                    applyGlass.add(new MethodInsnNode(Opcodes.INVOKESTATIC,
                            "dev/colorcc/app/LiquidSwitchControls", "applyActionGlass",
                            "(Landroid/view/View;)V", false));
                    action.instructions.insert(instruction, applyGlass);
                    glassButtons++;
                }
            }
            if (glassButtons != 1) throw new IllegalStateException("Expected one action button surface; found " + glassButtons);

            MethodNode switchStyle = find(type, "lambda$glassSwitch$5", "(Landroid/widget/Switch;)V");
            switchStyle.instructions.clear();
            switchStyle.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
            switchStyle.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC,
                    "dev/colorcc/app/LiquidSwitchControls", "apply", "(Landroid/widget/Switch;)V", false));
            switchStyle.instructions.add(new InsnNode(Opcodes.RETURN));
            switchStyle.maxStack = 1;
            switchStyle.maxLocals = 2;
            changed = true;
        } else if (entry.equals("dev/colorcc/app/NavBar.class")) {
            MethodNode constructor = find(type, "<init>",
                    "(Landroid/content/Context;Ldev/colorcc/app/GlassTheme;I"
                            + "[Ldev/colorcc/app/Glyphs$Kind;[Ljava/lang/String;)V");
            boolean alreadyFiltered = false;
            for (var instruction = constructor.instructions.getFirst(); instruction != null;
                 instruction = instruction.getNext()) {
                if (instruction instanceof MethodInsnNode call && call.owner.equals(FEATURE_CATALOG)) {
                    alreadyFiltered = true;
                    break;
                }
            }
            if (!alreadyFiltered) {
                MethodInsnNode superCall = null;
                for (var instruction = constructor.instructions.getFirst(); instruction != null;
                     instruction = instruction.getNext()) {
                    if (instruction instanceof MethodInsnNode call && call.getOpcode() == Opcodes.INVOKESPECIAL
                            && call.name.equals("<init>") && call.owner.equals("android/widget/LinearLayout")) {
                        superCall = call;
                        break;
                    }
                }
                if (superCall == null) {
                    throw new IllegalStateException("NavBar constructor superclass call missing");
                }
                InsnList filter = new InsnList();
                filter.add(new VarInsnNode(Opcodes.ALOAD, 4));
                filter.add(new VarInsnNode(Opcodes.ALOAD, 5));
                filter.add(new MethodInsnNode(Opcodes.INVOKESTATIC, FEATURE_CATALOG, "withoutIslandLabels",
                        "([Ldev/colorcc/app/Glyphs$Kind;[Ljava/lang/String;)[Ljava/lang/String;", false));
                filter.add(new VarInsnNode(Opcodes.ASTORE, 5));
                filter.add(new VarInsnNode(Opcodes.ALOAD, 4));
                filter.add(new MethodInsnNode(Opcodes.INVOKESTATIC, FEATURE_CATALOG, "withoutIsland",
                        "([Ldev/colorcc/app/Glyphs$Kind;)[Ldev/colorcc/app/Glyphs$Kind;", false));
                filter.add(new VarInsnNode(Opcodes.ASTORE, 4));
                constructor.instructions.insert(superCall, filter);
            }
            changed = true;
        } else if (entry.equals("dev/colorcc/app/GlassUiActivity.class")) {
            MethodNode showTab = find(type, "showTab", "(IZ)V");
            int changedThree = 0;
            int changedFour = 0;
            org.objectweb.asm.tree.AbstractInsnNode islandSelector = null;
            org.objectweb.asm.tree.AbstractInsnNode systemSelector = null;
            for (var instruction = showTab.instructions.getFirst(); instruction != null; ) {
                var next = instruction.getNext();
                if (instruction instanceof VarInsnNode load && load.getOpcode() == Opcodes.ILOAD && load.var == 1) {
                    var constant = next;
                    while (constant != null && constant.getOpcode() < 0) constant = constant.getNext();
                    var comparison = constant == null ? null : constant.getNext();
                    while (comparison != null && comparison.getOpcode() < 0) comparison = comparison.getNext();
                    if (constant != null && comparison instanceof JumpInsnNode jump
                            && (jump.getOpcode() == Opcodes.IF_ICMPEQ || jump.getOpcode() == Opcodes.IF_ICMPNE)) {
                        if (constant.getOpcode() == Opcodes.ICONST_3) {
                            islandSelector = constant;
                            changedThree++;
                        } else if (constant.getOpcode() == Opcodes.ICONST_4) {
                            systemSelector = constant;
                            changedFour++;
                        }
                    }
                }
                instruction = next;
            }
            if (changedThree != 1 || changedFour != 1) {
                throw new IllegalStateException("Could not isolate Dynamic Island and System tab selectors: "
                        + changedThree + "/" + changedFour);
            }
            showTab.instructions.set(islandSelector, new org.objectweb.asm.tree.IntInsnNode(Opcodes.BIPUSH, 99));
            showTab.instructions.set(systemSelector, new InsnNode(Opcodes.ICONST_3));
            LabelNode normalized = new LabelNode();
            InsnList normalizeSavedSystemTab = new InsnList();
            normalizeSavedSystemTab.add(new VarInsnNode(Opcodes.ILOAD, 1));
            normalizeSavedSystemTab.add(new InsnNode(Opcodes.ICONST_4));
            normalizeSavedSystemTab.add(new JumpInsnNode(Opcodes.IF_ICMPNE, normalized));
            normalizeSavedSystemTab.add(new InsnNode(Opcodes.ICONST_3));
            normalizeSavedSystemTab.add(new VarInsnNode(Opcodes.ISTORE, 1));
            normalizeSavedSystemTab.add(normalized);
            normalizeSavedSystemTab.add(new FrameNode(Opcodes.F_SAME, 0, null, 0, null));
            showTab.instructions.insert(normalizeSavedSystemTab);

            int pinLightToggleCalls = 0;
            for (MethodNode method : type.methods) {
                boolean pinLightLabelSeen = false;
                for (var instruction = method.instructions.getFirst(); instruction != null; ) {
                    var next = instruction.getNext();
                    if (instruction instanceof LdcInsnNode constant
                            && "gu_pin_press_light".equals(constant.cst)) {
                        pinLightLabelSeen = true;
                    } else if (instruction instanceof MethodInsnNode call && pinLightLabelSeen
                            && call.owner.equals("dev/colorcc/app/GlassUiActivity")
                            && call.name.equals("ccToggle")
                            && call.desc.equals("(Landroid/widget/LinearLayout;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)V")) {
                        InsnList discardArguments = new InsnList();
                        for (int i = 0; i < 5; i++) discardArguments.add(new InsnNode(Opcodes.POP));
                        method.instructions.insertBefore(instruction, discardArguments);
                        method.instructions.remove(instruction);
                        pinLightToggleCalls++;
                        pinLightLabelSeen = false;
                    }
                    instruction = next;
                }
            }
            if (pinLightToggleCalls != 1) {
                throw new IllegalStateException("Expected one PIN light settings row; found " + pinLightToggleCalls);
            }

            MethodNode systemTab = find(type, "systemTab", "(Landroid/widget/LinearLayout;)V");
            int livingClockToggleCalls = 0;
            for (var instruction = systemTab.instructions.getFirst(); instruction != null; ) {
                var next = instruction.getNext();
                if (instruction instanceof MethodInsnNode call
                        && call.owner.equals("dev/colorcc/app/GlassKit")
                        && call.name.equals("toggle")) {
                    livingClockToggleCalls++;
                    if (livingClockToggleCalls == 3) {
                        InsnList discardArguments = new InsnList();
                        for (int i = 0; i < 6; i++) discardArguments.add(new InsnNode(Opcodes.POP));
                        systemTab.instructions.insertBefore(instruction, discardArguments);
                        systemTab.instructions.remove(instruction);
                        var discardResult = next;
                        while (discardResult != null && discardResult.getOpcode() < 0) {
                            discardResult = discardResult.getNext();
                        }
                        if (discardResult == null || discardResult.getOpcode() != Opcodes.POP) {
                            throw new IllegalStateException("Living Clock toggle result was not discarded as expected");
                        }
                        systemTab.instructions.remove(discardResult);
                    }
                }
                instruction = next;
            }
            if (livingClockToggleCalls != 3) {
                throw new IllegalStateException("Expected three System-tab toggles including Living Clock; found "
                        + livingClockToggleCalls);
            }

            // Force standalone Quick Settings (Centre) tab only, hide bottom nav, and exit cleanly on Back.
            InsnList forceCentreTab = new InsnList();
            forceCentreTab.add(new InsnNode(Opcodes.ICONST_1));
            forceCentreTab.add(new VarInsnNode(Opcodes.ISTORE, 1));
            showTab.instructions.insert(forceCentreTab);

            MethodNode addNavBar = find(type, "addNavBar", "()V");
            boolean hidNav = false;
            for (var instruction = addNavBar.instructions.getFirst(); instruction != null; instruction = instruction.getNext()) {
                if (instruction.getOpcode() == Opcodes.RETURN) {
                    InsnList hideNav = new InsnList();
                    hideNav.add(new VarInsnNode(Opcodes.ALOAD, 0));
                    hideNav.add(new FieldInsnNode(Opcodes.GETFIELD, "dev/colorcc/app/GlassUiActivity", "nav", "Ldev/colorcc/app/NavBar;"));
                    hideNav.add(new org.objectweb.asm.tree.IntInsnNode(Opcodes.BIPUSH, 8));
                    hideNav.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, "dev/colorcc/app/NavBar", "setVisibility", "(I)V", false));
                    addNavBar.instructions.insertBefore(instruction, hideNav);
                    hidNav = true;
                    break;
                }
            }
            if (!hidNav) {
                throw new IllegalStateException("Could not hide NavBar in GlassUiActivity.addNavBar()");
            }

            MethodNode onBackPressed = find(type, "onBackPressed", "()V");
            boolean patchedBack = false;
            for (var instruction = onBackPressed.instructions.getFirst(); instruction != null; instruction = instruction.getNext()) {
                if (instruction instanceof FieldInsnNode field && field.name.equals("tab")) {
                    var next = field.getNext();
                    while (next != null && next.getOpcode() < 0) next = next.getNext();
                    if (next instanceof JumpInsnNode jump && jump.getOpcode() == Opcodes.IFEQ) {
                        onBackPressed.instructions.insertBefore(field, new InsnNode(Opcodes.POP));
                        onBackPressed.instructions.remove(field);
                        jump.setOpcode(Opcodes.GOTO);
                        patchedBack = true;
                        break;
                    }
                }
            }
            if (!patchedBack) {
                throw new IllegalStateException("Could not patch GlassUiActivity.onBackPressed()");
            }

            MethodNode centreTab = find(type, "centreTab", "(Landroid/widget/LinearLayout;)V");
            boolean addedLandscapeControls = false;
            for (var instruction = centreTab.instructions.getFirst(); instruction != null; instruction = instruction.getNext()) {
                if (instruction.getOpcode() == Opcodes.RETURN) {
                    InsnList addControls = new InsnList();
                    addControls.add(new VarInsnNode(Opcodes.ALOAD, 0));
                    addControls.add(new FieldInsnNode(Opcodes.GETFIELD, "dev/colorcc/app/GlassUiActivity", "ui", "Ldev/colorcc/app/GlassKit;"));
                    addControls.add(new VarInsnNode(Opcodes.ALOAD, 1));
                    addControls.add(new VarInsnNode(Opcodes.ALOAD, 0));
                    addControls.add(new FieldInsnNode(Opcodes.GETFIELD, "dev/colorcc/app/GlassUiActivity", "cc", "Ldev/colorcc/app/CcStore;"));
                    addControls.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "dev/colorcc/app/LandscapeControls", "add",
                            "(Ldev/colorcc/app/GlassKit;Landroid/widget/LinearLayout;Ldev/colorcc/app/CcStore;)V", false));
                    centreTab.instructions.insertBefore(instruction, addControls);
                    addedLandscapeControls = true;
                    break;
                }
            }
            if (!addedLandscapeControls) {
                throw new IllegalStateException("Could not add LandscapeControls to GlassUiActivity.centreTab()");
            }

            MethodNode pushToFramework = find(type, "pushToFramework", "()V");
            InsnList pushCc = new InsnList();
            pushCc.add(new VarInsnNode(Opcodes.ALOAD, 0));
            pushCc.add(new FieldInsnNode(Opcodes.GETFIELD, "dev/colorcc/app/GlassUiActivity", "cc", "Ldev/colorcc/app/CcStore;"));
            pushCc.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, "dev/colorcc/app/CcStore", "push", "()V", false));
            pushToFramework.instructions.insert(pushCc);
            changed = true;
        } else if (entry.equals("dev/colorcc/Panel.class")) {
            MethodNode hostTiles = find(type, "hostTiles", "()Ljava/util/List;");
            int enabledFallback = 0;
            for (var instruction = hostTiles.instructions.getFirst(); instruction != null;
                 instruction = instruction.getNext()) {
                if (instruction instanceof FieldInsnNode field && field.getOpcode() == Opcodes.GETSTATIC
                        && field.owner.equals("dev/colorcc/Hook") && field.name.equals("oneUi8")
                        && field.desc.equals("Z")) {
                    hostTiles.instructions.set(instruction, new InsnNode(Opcodes.ICONST_1));
                    enabledFallback++;
                }
            }
            if (enabledFallback != 1) {
                throw new IllegalStateException("Expected the One UI top-row tile fallback gate; found " + enabledFallback);
            }
            MethodNode wireTile = find(type, "wireTile",
                    "(Landroid/view/View;Ljava/lang/Object;Ldev/colorcc/Panel$Disc;)V");
            int returns = 0;
            for (var instruction = wireTile.instructions.getFirst(); instruction != null;
                 instruction = instruction.getNext()) {
                if (instruction.getOpcode() == Opcodes.RETURN) {
                    InsnList installPopup = new InsnList();
                    installPopup.add(new VarInsnNode(Opcodes.ALOAD, 0));
                    installPopup.add(new VarInsnNode(Opcodes.ALOAD, 1));
                    installPopup.add(new VarInsnNode(Opcodes.ALOAD, 2));
                    installPopup.add(new MethodInsnNode(Opcodes.INVOKESTATIC,
                            "dev/colorcc/WideTileTextPopup", "bind",
                            "(Ldev/colorcc/Panel;Landroid/view/View;Ljava/lang/Object;)V", false));
                    wireTile.instructions.insertBefore(instruction, installPopup);
                    returns++;
                }
            }
            if (returns != 1) throw new IllegalStateException("Expected one wireTile return; found " + returns);

            MethodNode watchTilt = find(type, "watchTilt", "(Z)V");
            watchTilt.instructions.clear();
            watchTilt.instructions.add(new InsnNode(Opcodes.RETURN));
            watchTilt.maxStack = 0;
            watchTilt.maxLocals = 2;
            MethodNode onTilt = find(type, "onTilt", "([F)V");
            onTilt.instructions.clear();
            onTilt.instructions.add(new InsnNode(Opcodes.RETURN));
            onTilt.maxStack = 0;
            onTilt.maxLocals = 2;
            MethodNode onSettledTilt = find(type, "onSettledL63", "()V");
            onSettledTilt.instructions.clear();
            onSettledTilt.instructions.add(new InsnNode(Opcodes.RETURN));
            onSettledTilt.maxStack = 0;
            onSettledTilt.maxLocals = 1;
            // 1. Keep Samsung native "noti_setting" and "clear_all" footer pills visible in portrait
            MethodNode clinit = find(type, "<clinit>", "()V");
            int unhiddenFooterTokens = 0;
            for (var instruction = clinit.instructions.getFirst(); instruction != null;
                 instruction = instruction.getNext()) {
                if (instruction instanceof LdcInsnNode constant
                        && ("noti_setting".equals(constant.cst) || "clear_all".equals(constant.cst))) {
                    constant.cst = "";
                    unhiddenFooterTokens++;
                }
            }
            if (unhiddenFooterTokens != 2) {
                throw new IllegalStateException("Expected 2 footer tokens in Panel.<clinit>; found " + unhiddenFooterTokens);
            }

            // 2. Run NotificationFooterClip.sync AFTER syncNotifChrome's visibility loop
            MethodNode swapStatus = find(type, "swapStatusRow", "()V");
            for (var ins = swapStatus.instructions.getFirst(); ins != null; ins = ins.getNext()) {
                if (ins.getOpcode() == Opcodes.RETURN) {
                    InsnList statusHook = new InsnList();
                    statusHook.add(new VarInsnNode(Opcodes.ALOAD, 0));
                    statusHook.add(new MethodInsnNode(Opcodes.INVOKESTATIC,
                            "dev/colorcc/StatusBarTransitionHelper", "apply",
                            "(Ldev/colorcc/Panel;)V", false));
                    swapStatus.instructions.insertBefore(ins, statusHook);
                }
            }

            MethodNode onOpen = find(type, "onOpen", "()V");
            for (var ins = onOpen.instructions.getFirst(); ins != null; ins = ins.getNext()) {
                if (ins.getOpcode() == Opcodes.RETURN) {
                    InsnList heal = new InsnList();
                    heal.add(new VarInsnNode(Opcodes.ALOAD, 0));
                    heal.add(new MethodInsnNode(Opcodes.INVOKESTATIC,
                            "dev/colorcc/HeaderLayoutHelper", "healUnboundCards",
                            "(Ldev/colorcc/Panel;)V", false));
                    onOpen.instructions.insertBefore(ins, heal);
                }
            }

            MethodNode syncChrome = find(type, "syncNotifChrome", "()V");
            int syncReturns = 0;
            for (var instruction = syncChrome.instructions.getFirst(); instruction != null;
                 instruction = instruction.getNext()) {
                if (instruction.getOpcode() == Opcodes.RETURN) {
                    InsnList clipNotifications = new InsnList();
                    clipNotifications.add(new VarInsnNode(Opcodes.ALOAD, 0));
                    clipNotifications.add(new MethodInsnNode(Opcodes.INVOKESTATIC,
                            "dev/colorcc/NotificationFooterClip", "sync",
                            "(Ldev/colorcc/Panel;)V", false));
                    syncChrome.instructions.insertBefore(instruction, clipNotifications);
                    syncReturns++;
                }
            }
            if (syncReturns < 1) {
                throw new IllegalStateException("Expected at least one return in syncNotifChrome");
            }
            LabelNode continueSync = new LabelNode();
            InsnList idleGuard = new InsnList();
            idleGuard.add(new VarInsnNode(Opcodes.ALOAD, 0));
            idleGuard.add(new MethodInsnNode(Opcodes.INVOKESTATIC,
                    "dev/colorcc/NotificationFooterClip", "shouldSkipIdleSync",
                    "(Ldev/colorcc/Panel;)Z", false));
            idleGuard.add(new JumpInsnNode(Opcodes.IFEQ, continueSync));
            idleGuard.add(new InsnNode(Opcodes.RETURN));
            idleGuard.add(continueSync);
            syncChrome.instructions.insert(idleGuard);

            MethodNode teardownChrome = find(type, "teardownNotifChrome", "()V");
            InsnList clearClip = new InsnList();
            clearClip.add(new VarInsnNode(Opcodes.ALOAD, 0));
            clearClip.add(new MethodInsnNode(Opcodes.INVOKESTATIC,
                    "dev/colorcc/NotificationFooterClip", "clear",
                    "(Ldev/colorcc/Panel;)V", false));
            teardownChrome.instructions.insert(clearClip);

            // 2b. Stock OneUI QS header arrangement (Time+Date inline left, Edit+Power+Settings right)
            for (MethodNode m : type.methods) {
                if ("<init>".equals(m.name)) {
                    for (var ins = m.instructions.getFirst(); ins != null; ins = ins.getNext()) {
                        if (ins.getOpcode() == Opcodes.RETURN) {
                            InsnList hdr = new InsnList();
                            hdr.add(new VarInsnNode(Opcodes.ALOAD, 0));
                            hdr.add(new MethodInsnNode(Opcodes.INVOKESTATIC,
                                    "dev/colorcc/HeaderLayoutHelper", "applyStockQsHeader",
                                    "(Ldev/colorcc/Panel;)V", false));
                            m.instructions.insertBefore(ins, hdr);
                        }
                    }
                }
            }

            // 3. Merged LandscapeHelper hooks (previously unreachable due to duplicate Panel.class branch!)
            for (MethodNode m : type.methods) {
                if (m.name.equals("contains") && m.desc.equals("(Landroid/view/View;FF)Z")) {
                    int firstArg = (m.access & Opcodes.ACC_STATIC) != 0 ? 0 : 1;
                    m.instructions.clear();
                    m.instructions.add(new VarInsnNode(Opcodes.ALOAD, firstArg));
                    m.instructions.add(new VarInsnNode(Opcodes.FLOAD, firstArg + 1));
                    m.instructions.add(new VarInsnNode(Opcodes.FLOAD, firstArg + 2));
                    m.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "dev/colorcc/LandscapeHelper",
                            "contains", "(Landroid/view/View;FF)Z", false));
                    m.instructions.add(new InsnNode(Opcodes.IRETURN));
                    m.maxStack = 3;
                    m.maxLocals = firstArg + 3;
                }
            }

            MethodNode headerTouch = find(type, "headerTouch", "(Landroid/view/MotionEvent;)Z");
            LabelNode continueHeaderTouch = new LabelNode();
            InsnList edgeTouchGuard = new InsnList();
            edgeTouchGuard.add(new VarInsnNode(Opcodes.ALOAD, 0));
            edgeTouchGuard.add(new VarInsnNode(Opcodes.ALOAD, 1));
            edgeTouchGuard.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "dev/colorcc/LandscapeHelper",
                    "handleShadeTouch", "(Landroid/view/ViewGroup;Landroid/view/MotionEvent;)Z", false));
            edgeTouchGuard.add(new JumpInsnNode(Opcodes.IFEQ, continueHeaderTouch));
            edgeTouchGuard.add(new InsnNode(Opcodes.ICONST_1));
            edgeTouchGuard.add(new InsnNode(Opcodes.IRETURN));
            edgeTouchGuard.add(continueHeaderTouch);
            edgeTouchGuard.add(new FrameNode(Opcodes.F_SAME, 0, null, 0, null));
            headerTouch.instructions.insert(edgeTouchGuard);

            // Disable panel-to-panel horizontal swipe when GlassEffects.disablePanelSwipe is enabled
            MethodNode blocksSlide = find(type, "blocksShadeSlide", "(Landroid/view/MotionEvent;)Z");
            LabelNode allowSlide = new LabelNode();
            InsnList swipeLock = new InsnList();
            swipeLock.add(new FieldInsnNode(Opcodes.GETSTATIC, "dev/colorcc/GlassEffects", "disablePanelSwipe", "Z"));
            swipeLock.add(new JumpInsnNode(Opcodes.IFEQ, allowSlide));
            swipeLock.add(new InsnNode(Opcodes.ICONST_1));
            swipeLock.add(new InsnNode(Opcodes.IRETURN));
            swipeLock.add(allowSlide);
            swipeLock.add(new FrameNode(Opcodes.F_SAME, 0, null, 0, null));
            blocksSlide.instructions.insert(swipeLock);

            // Long-press on tiles without popup/settings launches the respective app instead of App Info
            MethodNode wireLong = find(type, "wireTileStep76", "(Ljava/lang/Object;Landroid/view/View;)V");
            LabelNode continueLong = new LabelNode();
            InsnList longHook = new InsnList();
            longHook.add(new VarInsnNode(Opcodes.ALOAD, 0));
            longHook.add(new VarInsnNode(Opcodes.ALOAD, 1));
            longHook.add(new VarInsnNode(Opcodes.ALOAD, 2));
            longHook.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "dev/colorcc/TileLongPressHelper",
                    "handleLongPress", "(Ldev/colorcc/Panel;Ljava/lang/Object;Landroid/view/View;)Z", false));
            longHook.add(new JumpInsnNode(Opcodes.IFEQ, continueLong));
            longHook.add(new InsnNode(Opcodes.RETURN));
            longHook.add(continueLong);
            longHook.add(new FrameNode(Opcodes.F_SAME, 0, null, 0, null));
            wireLong.instructions.insert(longHook);

            MethodNode fitOpen = find(type, "lambda$onOpen$6", "()V");
            for (var instruction = fitOpen.instructions.getFirst(); instruction != null; instruction = instruction.getNext()) {
                if (instruction.getOpcode() == Opcodes.RETURN) {
                    InsnList adjust = new InsnList();
                    adjust.add(new VarInsnNode(Opcodes.ALOAD, 0));
                    adjust.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "dev/colorcc/LandscapeHelper",
                            "adjustLandscapeLayout", "(Landroid/view/ViewGroup;)V", false));
                    fitOpen.instructions.insertBefore(instruction, adjust);
                }
            }

            // Run landscape profile & scale synchronously at the start of Panel.openNow()
            // so bottom-row buttons on phones work on Frame 0 with zero delay!
            MethodNode openNow = find(type, "openNow", "()V");
            InsnList syncOpen = new InsnList();
            syncOpen.add(new VarInsnNode(Opcodes.ALOAD, 0));
            syncOpen.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "dev/colorcc/LandscapeHelper",
                    "syncOrientationProfile", "(Landroid/view/ViewGroup;)V", false));
            syncOpen.add(new VarInsnNode(Opcodes.ALOAD, 0));
            syncOpen.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "dev/colorcc/LandscapeHelper",
                    "adjustLandscapeLayout", "(Landroid/view/ViewGroup;)V", false));
            openNow.instructions.insert(syncOpen);

            // Trigger notification entrance animation on shade expansion
            MethodNode shadeExp = find(type, "onShadeExpansionL46", "(F)V");
            InsnList notifExp = new InsnList();
            notifExp.add(new VarInsnNode(Opcodes.ALOAD, 0));
            notifExp.add(new VarInsnNode(Opcodes.FLOAD, 1));
            notifExp.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "dev/colorcc/unified/FluidMotion",
                    "onShadeExpansion", "(Landroid/view/View;F)V", false));
            shadeExp.instructions.insert(notifExp);

            // Sync separate portrait/landscape profile right after reloadOptions()
            MethodNode reloadOpts = find(type, "reloadOptions", "()V");
            for (var ins = reloadOpts.instructions.getFirst(); ins != null; ins = ins.getNext()) {
                if (ins.getOpcode() == Opcodes.RETURN) {
                    InsnList syncProf = new InsnList();
                    syncProf.add(new VarInsnNode(Opcodes.ALOAD, 0));
                    syncProf.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "dev/colorcc/LandscapeHelper",
                            "syncOrientationProfile", "(Landroid/view/ViewGroup;)V", false));
                    reloadOpts.instructions.insertBefore(ins, syncProf);
                }
            }

            // Trim landscape top padding inside Panel.onLayout (36dp -> 12dp) for cleaner 2-pane fit
            MethodNode onLayout = find(type, "onLayout", "(ZIIII)V");
            boolean sawLandscapeCheck = false;
            for (var ins = onLayout.instructions.getFirst(); ins != null; ins = ins.getNext()) {
                if (ins instanceof MethodInsnNode call && call.name.equals("landscape") && call.desc.equals("()Z")) {
                    sawLandscapeCheck = true;
                } else if (sawLandscapeCheck && ins instanceof LdcInsnNode ldc
                        && ldc.cst instanceof Float f && Math.abs(f - 36.0f) < 0.01f) {
                    ldc.cst = Float.valueOf(12.0f);
                    sawLandscapeCheck = false;
                } else if (ins.getOpcode() == Opcodes.RETURN) {
                    InsnList syncLayout = new InsnList();
                    syncLayout.add(new VarInsnNode(Opcodes.ALOAD, 0));
                    syncLayout.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "dev/colorcc/LandscapeHelper",
                            "adjustLandscapeLayout", "(Landroid/view/ViewGroup;)V", false));
                    onLayout.instructions.insertBefore(ins, syncLayout);
                }
            }
            changed = true;
        } else if (entry.equals("dev/colorcc/NotifCards.class")) {
            MethodNode drawGroupStack = find(type, "drawGroupStack",
                    "(Landroid/graphics/Canvas;Landroid/view/ViewGroup;Landroid/view/View;)V");
            drawGroupStack.instructions.clear();
            drawGroupStack.instructions.add(new InsnNode(Opcodes.RETURN));
            drawGroupStack.maxStack = 0;
            drawGroupStack.maxLocals = 3;
            changed = true;
        } else if (entry.equals("dev/colorcc/SideSlide.class")) {
            int hookedSwitches = 0;
            for (MethodNode m : type.methods) {
                if ((m.name.equals("qsIn") && m.desc.equals("(J)Z"))
                        || (m.name.equals("qsBack") && m.desc.equals("(J)V"))) {
                    for (var ins = m.instructions.getFirst(); ins != null; ins = ins.getNext()) {
                        if (ins instanceof MethodInsnNode call && call.name.equals("onSlideIn")
                                && call.desc.equals("()V")) {
                            m.instructions.insert(ins, new MethodInsnNode(
                                    Opcodes.INVOKESTATIC, "dev/colorcc/GlassEffects",
                                    "onPanelSwitch", "()V", false));
                            hookedSwitches++;
                        }
                    }
                } else if (m.name.equals("qsOut") && m.desc.equals("(J)V")) {
                    for (var ins = m.instructions.getFirst(); ins != null; ins = ins.getNext()) {
                        if (ins instanceof FieldInsnNode field && field.getOpcode() == Opcodes.PUTFIELD
                                && field.name.equals("target") && field.desc.equals("F")) {
                            InsnList slideNotif = new InsnList();
                            slideNotif.add(new MethodInsnNode(
                                    Opcodes.INVOKESTATIC, "dev/colorcc/GlassEffects",
                                    "onPanelSwitch", "()V", false));
                            slideNotif.add(new MethodInsnNode(
                                    Opcodes.INVOKESTATIC, "dev/colorcc/unified/FluidMotion",
                                    "onSlideToNotifications", "()V", false));
                            m.instructions.insert(ins, slideNotif);
                            hookedSwitches++;
                        }
                    }
                }
            }
            if (hookedSwitches < 3) {
                throw new IllegalStateException("Expected SideSlide switch hooks; found " + hookedSwitches);
            }
            changed = true;
        } else if (entry.equals("dev/colorcc/Hook.class")) {
            int removedPinHooks = 0;
            for (MethodNode method : type.methods) {
                for (var instruction = method.instructions.getFirst(); instruction != null; ) {
                    var next = instruction.getNext();
                    if (instruction instanceof MethodInsnNode call
                            && call.getOpcode() == Opcodes.INVOKESTATIC
                            && call.owner.equals("dev/colorcc/PinPressLight")
                            && call.name.equals("install")
                            && call.desc.equals("(Ljava/lang/ClassLoader;)V")) {
                        method.instructions.insertBefore(instruction, new InsnNode(Opcodes.POP));
                        method.instructions.remove(instruction);
                        removedPinHooks++;
                    }
                    instruction = next;
                }
            }
            if (removedPinHooks != 1) {
                throw new IllegalStateException("Expected one PIN key-light hook; found " + removedPinHooks);
            }
            MethodNode logM = find(type, "log", "(Ljava/lang/String;)V");
            InsnList toLogcat = new InsnList();
            toLogcat.add(new LdcInsnNode("GlassUI"));
            toLogcat.add(new VarInsnNode(Opcodes.ALOAD, 0));
            toLogcat.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "android/util/Log", "i", "(Ljava/lang/String;Ljava/lang/String;)I", false));
            toLogcat.add(new InsnNode(Opcodes.POP));
            logM.instructions.insert(toLogcat);
            MethodNode fade = find(type, "fadeShadeBlur", "(F)V");
            fade.instructions.clear();
            fade.instructions.add(new VarInsnNode(Opcodes.FLOAD, 0));
            fade.instructions.add(new InsnNode(Opcodes.FCONST_0));
            fade.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "java/lang/Math", "max", "(FF)F", false));
            fade.instructions.add(new InsnNode(Opcodes.FCONST_1));
            fade.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "java/lang/Math", "min", "(FF)F", false));
            fade.instructions.add(new VarInsnNode(Opcodes.FSTORE, 1));
            // Smoothstep keeps the collapsed and fully-open endpoints fixed while
            // easing the wallpaper-glass transition at both ends.
            fade.instructions.add(new VarInsnNode(Opcodes.FLOAD, 1));
            fade.instructions.add(new VarInsnNode(Opcodes.FLOAD, 1));
            fade.instructions.add(new InsnNode(Opcodes.FMUL));
            fade.instructions.add(new LdcInsnNode(Float.valueOf(3.0f)));
            fade.instructions.add(new InsnNode(Opcodes.FCONST_2));
            fade.instructions.add(new VarInsnNode(Opcodes.FLOAD, 1));
            fade.instructions.add(new InsnNode(Opcodes.FMUL));
            fade.instructions.add(new InsnNode(Opcodes.FSUB));
            fade.instructions.add(new InsnNode(Opcodes.FMUL));
            fade.instructions.add(new FieldInsnNode(Opcodes.PUTSTATIC, "dev/colorcc/Hook", "shadeBlurWanted", "F"));
            fade.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC,
                    "dev/colorcc/Hook", "refreshShadeBlurAlpha", "()V", false));
            fade.instructions.add(new InsnNode(Opcodes.RETURN));
            fade.maxStack = 4;
            fade.maxLocals = 2;
            changed = true;
        } else if (entry.startsWith("dev/colorcc/Hook$")) {
            int touchCallbacks = 0;
            for (MethodNode method : type.methods) {
                if (!method.name.equals("beforeHookedMethod")
                        || !method.desc.equals("(Ldev/colorcc/compat/XC_MethodHook$MethodHookParam;)V")) {
                    continue;
                }
                boolean handlesDragDown = false;
                for (var instruction = method.instructions.getFirst(); instruction != null;
                     instruction = instruction.getNext()) {
                    if (instruction instanceof MethodInsnNode call
                            && call.owner.equals("dev/colorcc/Hook")
                            && call.name.equals("syncPullSplit")) {
                        handlesDragDown = true;
                        break;
                    }
                }
                if (handlesDragDown) {
                    InsnList followFinger = new InsnList();
                    followFinger.add(new VarInsnNode(Opcodes.ALOAD, 1));
                    followFinger.add(new FieldInsnNode(Opcodes.GETFIELD,
                            "dev/colorcc/compat/XC_MethodHook$MethodHookParam", "args", "[Ljava/lang/Object;"));
                    followFinger.add(new InsnNode(Opcodes.ICONST_0));
                    followFinger.add(new InsnNode(Opcodes.AALOAD));
                    followFinger.add(new org.objectweb.asm.tree.TypeInsnNode(Opcodes.CHECKCAST, "android/view/MotionEvent"));
                    followFinger.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "dev/colorcc/Hook",
                            "-$$Nest$sfgetpanel", "()Ldev/colorcc/Panel;", false));
                    followFinger.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "dev/colorcc/TouchLight", "shadeTouch",
                            "(Landroid/view/MotionEvent;Ldev/colorcc/Panel;)V", false));
                    method.instructions.insert(followFinger);
                    touchCallbacks++;
                }
            }
            if (touchCallbacks > 1) {
                throw new IllegalStateException("Found multiple shade drag touch callbacks: " + touchCallbacks);
            }
            if (touchCallbacks == 1) {
                if (shadeTouchPatched) throw new IllegalStateException("Shade drag touch callback patched twice");
                shadeTouchPatched = true;
                changed = true;
            }
        }

        if (!changed) {
            return bytes;
        }
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        type.accept(writer);
        return writer.toByteArray();
    }

    private static String findOuterField(ClassNode type, String desc) {
        for (FieldNode f : type.fields) if (desc.equals(f.desc)) return f.name;
        throw new IllegalStateException("Missing outer field " + desc + " in " + type.name);
    }

    private static MethodNode find(ClassNode type, String name, String descriptor) {
        for (MethodNode method : type.methods) {
            if (method.name.equals(name) && method.desc.equals(descriptor)) {
                return method;
            }
        }
        throw new IllegalStateException("Required method missing: " + type.name + "." + name + descriptor);
    }

    private static String migrateString(String value) {
        return value.replace(OLD_APP_ID, NEW_APP_ID).replace(OLD_REPOSITORY, NEW_REPOSITORY);
    }

    private static void patchJar(Path jar, boolean[] found, Path replacements,
                                 Set<String> missingReplacementClasses) throws Exception {
        Path temp = jar.resolveSibling(jar.getFileName() + ".tmp");
        try (ZipFile input = new ZipFile(jar.toFile());
             ZipOutputStream output = new ZipOutputStream(Files.newOutputStream(temp))) {
            Enumeration<? extends ZipEntry> entries = input.entries();
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                byte[] bytes;
                try (InputStream stream = input.getInputStream(entry)) {
                    bytes = stream.readAllBytes();
                }
                String name = entry.getName();
                if (name.equals("dev/colorcc/PinPressLight.class")
                        || name.startsWith("dev/colorcc/PinPressLight$")
                        || name.startsWith("dev/colorcc/unified/DynamicIsland")
                        || name.startsWith("dev/colorcc/unified/LivingClock")
                        || name.startsWith("dev/colorcc/unified/WidgetGlass")
                        || name.startsWith("dev/colorcc/unified/FolderResize")
                        || name.startsWith("dev/colorcc/unified/FolderShape")
                        || name.startsWith("dev/colorcc/unified/HomeBadges")
                        || name.startsWith("dev/colorcc/unified/VolumePlacement")
                        || name.startsWith("dev/colorcc/app/GlassUiActivity")
                        || name.startsWith("dev/colorcc/app/GlassKit")
                        || name.startsWith("dev/colorcc/app/NavBar")
                        || name.startsWith("dev/colorcc/app/Strings")
                        || name.startsWith("dev/colorcc/app/PillSlider")
                        || name.startsWith("dev/colorcc/app/LiquidSwitchControls")
                        || name.startsWith("dev/colorcc/app/LandscapeControls")
                        || name.startsWith("kotlin/")
                        || name.startsWith("kotlinx/")
                        || name.startsWith("androidx/annotation/")
                        || name.startsWith("androidx/collection/")
                        || name.startsWith("androidx/core/")
                        || name.startsWith("androidx/lifecycle/")
                        || name.startsWith("androidx/activity/")
                        || name.startsWith("androidx/savedstate/")
                        || name.startsWith("androidx/arch/")
                        || name.startsWith("org/jetbrains/annotations/")
                        || name.startsWith("org/intellij/lang/annotations/")) {
                    continue;
                }
                Path replacement = replacements.resolve(name).normalize();
                boolean replaced = Files.isRegularFile(replacement);
                if (replaced) {
                    bytes = Files.readAllBytes(replacement);
                    bytes = patch(name, bytes);
                    for (int i = 0; i < TARGETS.length; i++) {
                        if (name.equals(TARGETS[i])) found[i] = true;
                    }
                } else if (name.endsWith(".class")) {
                    bytes = patch(name, bytes);
                    for (int i = 0; i < TARGETS.length; i++) {
                        if (name.equals(TARGETS[i])) found[i] = true;
                    }
                }
                ZipEntry copy = new ZipEntry(name);
                copy.setTime(entry.getTime());
                output.putNextEntry(copy);
                output.write(bytes);
                output.closeEntry();
            }
            // Some runtime helpers are genuinely new classes rather than replacements
            // for a class already present in one of the supplied DEX JARs. Include
            // those once so bytecode patches that reference them remain resolvable.
            if (jar.getFileName().toString().equals("glassui-classes.dex.jar")) {
                for (String name : missingReplacementClasses) {
                    Path replacement = replacements.resolve(name).normalize();
                    if (!Files.isRegularFile(replacement)) continue;
                    output.putNextEntry(new ZipEntry(name));
                    output.write(Files.readAllBytes(replacement));
                    output.closeEntry();
                }
            }
        }
        Files.move(temp, jar, StandardCopyOption.REPLACE_EXISTING);
    }

    public static void main(String[] args) throws Exception {
        if (args.length < 2) throw new IllegalArgumentException("Expected replacement classes directory and runtime JARs");
        Path replacements = Path.of(args[0]);
        boolean[] found = new boolean[TARGETS.length];
        Set<String> runtimeEntries = new HashSet<>();
        for (int i = 1; i < args.length; i++) {
            try (ZipFile runtime = new ZipFile(Path.of(args[i]).toFile())) {
                Enumeration<? extends ZipEntry> entries = runtime.entries();
                while (entries.hasMoreElements()) runtimeEntries.add(entries.nextElement().getName());
            }
        }
        Set<String> missingReplacementClasses = new TreeSet<>();
        try (var paths = Files.walk(replacements)) {
            paths.filter(Files::isRegularFile).filter(path -> path.toString().endsWith(".class"))
                    .forEach(path -> {
                        String name = replacements.relativize(path).toString().replace('\\', '/');
                        if (!runtimeEntries.contains(name)) missingReplacementClasses.add(name);
                    });
        }
        for (int i = 1; i < args.length; i++) {
            Path jar = Path.of(args[i]);
            patchJar(jar, found, replacements, missingReplacementClasses);
        }
        for (int i = 0; i < found.length; i++) {
            if (!found[i]) {
                throw new IllegalStateException("Required runtime class missing: " + TARGETS[i]);
            }
        }
        if (!shadeTouchPatched) {
            throw new IllegalStateException("Could not find the SystemUI shade drag touch callback");
        }
        System.out.println("Removed Glass folders and Dynamic Island app entry points from runtime class copies.");
    }
}
