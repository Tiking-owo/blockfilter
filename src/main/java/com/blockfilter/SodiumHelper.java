package com.blockfilter;

import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.world.level.block.state.BlockState;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.Field;

public final class SodiumHelper {
    private static volatile boolean contextInitialized = false;
    private static MethodHandle getStateHandle;
    private static MethodHandle setForceOpaqueHandle;

    private static volatile boolean quadInitialized = false;
    private static MethodHandle setRenderTypeHandle;
    private static MethodHandle getColorHandle;
    private static MethodHandle setColorHandle;

    private SodiumHelper() {
    }

    private static void initContext(Object renderer) {
        if (contextInitialized) {
            return;
        }
        synchronized (SodiumHelper.class) {
            if (contextInitialized) {
                return;
            }
            try {
                Class<?> baseClass = renderer.getClass().getSuperclass();
                MethodHandles.Lookup lookup = MethodHandles.lookup();
                Field stateField = baseClass.getDeclaredField("state");
                stateField.setAccessible(true);
                getStateHandle = lookup.unreflectGetter(stateField);

                Field forceOpaqueField = baseClass.getDeclaredField("forceOpaque");
                forceOpaqueField.setAccessible(true);
                setForceOpaqueHandle = lookup.unreflectSetter(forceOpaqueField);
            } catch (Throwable ignored) {
                getStateHandle = null;
                setForceOpaqueHandle = null;
            }
            contextInitialized = true;
        }
    }

    private static void initQuad(Object quad) {
        if (quadInitialized) {
            return;
        }
        synchronized (SodiumHelper.class) {
            if (quadInitialized) {
                return;
            }
            try {
                Class<?> quadClass = quad.getClass();
                MethodHandles.Lookup lookup = MethodHandles.publicLookup();
                setRenderTypeHandle = lookup.findVirtual(
                        quadClass,
                        "setRenderType",
                        MethodType.methodType(quadClass, ChunkSectionLayer.class)
                );
                getColorHandle = lookup.findVirtual(
                        quadClass,
                        "getColor",
                        MethodType.methodType(int.class, int.class)
                );
                setColorHandle = lookup.findVirtual(
                        quadClass,
                        "setColor",
                        MethodType.methodType(quadClass, int.class, int.class)
                );
            } catch (Throwable ignored) {
                setRenderTypeHandle = null;
                getColorHandle = null;
                setColorHandle = null;
            }
            quadInitialized = true;
        }
    }

    public static void handleProcessQuad(Object renderer, Object quad) {
        if (!BlockFilterConfig.isEnabled() || BlockFilterConfig.getMode() != BlockFilterConfig.FilterMode.TRANSLUCENT) {
            return;
        }
        if (!contextInitialized) {
            initContext(renderer);
        }
        if (getStateHandle == null) {
            return;
        }
        try {
            BlockState state = (BlockState) getStateHandle.invoke(renderer);
            if (!BlockFilterConfig.shouldMakeTranslucent(state)) {
                return;
            }
            if (setForceOpaqueHandle != null) {
                setForceOpaqueHandle.invoke(renderer, false);
            }
            if (!quadInitialized) {
                initQuad(quad);
            }
            if (setRenderTypeHandle != null) {
                setRenderTypeHandle.invoke(quad, ChunkSectionLayer.TRANSLUCENT);
            }
            if (getColorHandle != null && setColorHandle != null) {
                int alpha = BlockFilterConfig.getTranslucentAlpha() & 0xFF;
                for (int i = 0; i < 4; i++) {
                    int color = (int) getColorHandle.invoke(quad, i);
                    int updated = (color & 0x00FFFFFF) | (alpha << 24);
                    setColorHandle.invoke(quad, i, updated);
                }
            }
        } catch (Throwable ignored) {
        }
    }
}
