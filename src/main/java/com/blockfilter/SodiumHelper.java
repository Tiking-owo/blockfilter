package com.blockfilter;

import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.Field;

public final class SodiumHelper {
    private static final int FULL_BRIGHT = 0x00F000F0;

    private static volatile boolean contextInitialized = false;
    private static MethodHandle getStateHandle;
    private static MethodHandle getPosHandle;
    private static MethodHandle setForceOpaqueHandle;
    private static MethodHandle getQuadLightDataHandle;
    private static MethodHandle getBrArrayHandle;

    private static volatile boolean quadInitialized = false;
    private static MethodHandle setRenderTypeHandle;
    private static MethodHandle setEmissiveHandle;
    private static MethodHandle setLightHandle;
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

                Field posField = baseClass.getDeclaredField("pos");
                posField.setAccessible(true);
                getPosHandle = lookup.unreflectGetter(posField);

                Field forceOpaqueField = baseClass.getDeclaredField("forceOpaque");
                forceOpaqueField.setAccessible(true);
                setForceOpaqueHandle = lookup.unreflectSetter(forceOpaqueField);

                Field lightDataField = baseClass.getDeclaredField("quadLightData");
                lightDataField.setAccessible(true);
                getQuadLightDataHandle = lookup.unreflectGetter(lightDataField);

                Field brField = lightDataField.getType().getDeclaredField("br");
                brField.setAccessible(true);
                getBrArrayHandle = lookup.unreflectGetter(brField);
            } catch (Throwable ignored) {
                getStateHandle = null;
                getPosHandle = null;
                setForceOpaqueHandle = null;
                getQuadLightDataHandle = null;
                getBrArrayHandle = null;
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
                setEmissiveHandle = lookup.findVirtual(
                        quadClass,
                        "setEmissive",
                        MethodType.methodType(quadClass, boolean.class)
                );
                setLightHandle = lookup.findVirtual(
                        quadClass,
                        "setLight",
                        MethodType.methodType(quadClass, int.class, int.class)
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
                setEmissiveHandle = null;
                setLightHandle = null;
                getColorHandle = null;
                setColorHandle = null;
            }
            quadInitialized = true;
        }
    }

    public static void onProcessQuadHead(Object renderer, Object quad) {
        if (!BlockFilterConfig.isEnabled()) {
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
            BlockPos pos = getPosHandle != null ? (BlockPos) getPosHandle.invoke(renderer) : null;
            if (!quadInitialized) {
                initQuad(quad);
            }
            if (BlockFilterConfig.shouldMakeTranslucent(state, pos)) {
                if (setForceOpaqueHandle != null) {
                    setForceOpaqueHandle.invoke(renderer, false);
                }
                if (setRenderTypeHandle != null) {
                    setRenderTypeHandle.invoke(quad, ChunkSectionLayer.TRANSLUCENT);
                }
            } else if (!BlockFilterConfig.shouldFilter(state, pos)) {
                if (setEmissiveHandle != null) {
                    setEmissiveHandle.invoke(quad, true);
                }
            }
        } catch (Throwable ignored) {
        }
    }

    public static void onBeforeBufferQuad(Object renderer, Object quad) {
        if (!BlockFilterConfig.isEnabled()) {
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
            BlockPos pos = getPosHandle != null ? (BlockPos) getPosHandle.invoke(renderer) : null;
            if (!quadInitialized) {
                initQuad(quad);
            }
            if (BlockFilterConfig.shouldMakeTranslucent(state, pos)) {
                if (getColorHandle != null && setColorHandle != null) {
                    int alpha = BlockFilterConfig.getTranslucentAlpha() & 0xFF;
                    for (int i = 0; i < 4; i++) {
                        int color = (int) getColorHandle.invoke(quad, i);
                        int updated = (color & 0x00FFFFFF) | (alpha << 24);
                        setColorHandle.invoke(quad, i, updated);
                    }
                }
            } else if (!BlockFilterConfig.shouldFilter(state, pos)) {
                if (setLightHandle != null) {
                    for (int i = 0; i < 4; i++) {
                        setLightHandle.invoke(quad, i, FULL_BRIGHT);
                    }
                }
                if (getQuadLightDataHandle != null && getBrArrayHandle != null) {
                    Object lightData = getQuadLightDataHandle.invoke(renderer);
                    if (lightData != null) {
                        float[] br = (float[]) getBrArrayHandle.invoke(lightData);
                        if (br != null && br.length >= 4) {
                            br[0] = 1.0F;
                            br[1] = 1.0F;
                            br[2] = 1.0F;
                            br[3] = 1.0F;
                        }
                    }
                }
            }
        } catch (Throwable ignored) {
        }
    }
}
