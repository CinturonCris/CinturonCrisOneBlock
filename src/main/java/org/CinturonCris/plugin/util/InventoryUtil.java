package org.CinturonCris.plugin.util;

import com.hypixel.hytale.component.ComponentType;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import javax.annotation.Nullable;
import java.lang.reflect.Method;

/**
 * Utilities para verificar el inventario del jugador
 */
public class InventoryUtil {
    
    /**
     * Verifica si el jugador tiene espacio en su inventario
     * @param player El jugador
     * @param ref La referencia del EntityStore
     * @param store El store del EntityStore
     * @return true si hay al menos un slot vacío, false si el inventario está lleno
     */
    public static boolean hasInventorySpace(@Nullable Player player, @Nullable Ref<EntityStore> ref, @Nullable Store<EntityStore> store) {
        if (player == null || ref == null || store == null) {
            return false;
        }
        
        try {
            // Intentar obtener el componente de inventario usando reflexión
            // El componente puede estar en diferentes paquetes dependiendo de la versión de Hytale
            Object inventory = null;
            ComponentType inventoryType = null;
            
            // Intentar diferentes nombres de clase posibles
            String[] possibleClassNames = {
                "com.hypixel.hytale.server.core.modules.entity.component.InventoryComponent",
                "com.hypixel.hytale.server.core.entity.component.InventoryComponent",
                "com.hypixel.hytale.component.inventory.InventoryComponent"
            };
            
            for (String className : possibleClassNames) {
                try {
                    Class<?> inventoryClass = Class.forName(className);
                    Method getComponentTypeMethod = inventoryClass.getMethod("getComponentType");
                    inventoryType = (ComponentType) getComponentTypeMethod.invoke(null);
                    inventory = store.getComponent(ref, inventoryType);
                    if (inventory != null) {
                        break;
                    }
                } catch (Exception e) {
                    // Continuar con el siguiente nombre de clase
                }
            }
            
            if (inventory == null) {
                // Si no hay componente de inventario, asumir que hay espacio (modo creativo o similar)
                return true;
            }
            
            // Intentar obtener el tamaño del inventario y verificar slots vacíos
            try {
                Method getInventorySizeMethod = inventory.getClass().getMethod("getInventorySize");
                int inventorySize = (Integer) getInventorySizeMethod.invoke(inventory);
                
                Method getItemMethod = inventory.getClass().getMethod("getItem", int.class);
                for (int i = 0; i < inventorySize; i++) {
                    Object item = getItemMethod.invoke(inventory, i);
                    if (item == null) {
                        return true; // Slot vacío encontrado
                    }
                    // Intentar verificar si el item está vacío
                    try {
                        Method isEmptyMethod = item.getClass().getMethod("isEmpty");
                        Boolean isEmpty = (Boolean) isEmptyMethod.invoke(item);
                        if (isEmpty != null && isEmpty) {
                            return true; // Slot vacío encontrado
                        }
                    } catch (Exception e) {
                        // Si no tiene método isEmpty, asumir que el item no está vacío
                    }
                }
                
                return false; // No hay slots vacíos
            } catch (Exception e) {
                // Si hay error al acceder a los métodos, asumir que hay espacio
                System.err.println("Error accediendo al inventario: " + e.getMessage());
                return true;
            }
        } catch (Exception e) {
            // Si hay algún error al verificar, asumir que hay espacio para no bloquear la operación
            System.err.println("Error verificando inventario: " + e.getMessage());
            return true;
        }
    }
}
