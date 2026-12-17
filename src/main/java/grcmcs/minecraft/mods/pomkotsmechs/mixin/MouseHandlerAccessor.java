package grcmcs.minecraft.mods.pomkotsmechs.mixin;

import net.minecraft.client.MouseHandler;
import net.minecraft.client.input.MouseButtonInfo;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * FIX(26.3): MouseHandler.isLeftPressed() is only updated while no screen is open. activeButton tracks the raw button
 * state in every context, like the 1.20.1 GLFW.glfwGetMouseButton query that ImageButton used.
 */
@Mixin(MouseHandler.class)
public interface MouseHandlerAccessor {
    @Accessor("activeButton")
    @Nullable MouseButtonInfo pomkotsmechs$getActiveButton();
}
