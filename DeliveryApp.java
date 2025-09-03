import java.util.*;

public class DeliveryApp {
    public static void main(String[] args) {
        // 1) Crear restaurante y cargar menú
        Restaurante r = new Restaurante("La Cocina de Sol");
        r.agregarItemMenu("Milanesa", 4200);
        r.agregarItemMenu("Empanadas (x3)", 2500);
        r.agregarItemMenu("Bebida 500ml", 1200);

        // 2) Crear cliente y repartidor
        Cliente c = new Cliente("Agustín Y.", "Av. Siempreviva 742", "+54 9 376X-XXX");
        Repartidor d = new Repartidor("Lucas");

        // 3) Crear pedido y agregar ítems
        Pedido p = new Pedido(r, c);
        p.agregarItem("Milanesa", 2);
        p.agregarItem("Bebida 500ml", 1);

        System.out.println("Pedido creado: " + p);
        System.out.printf("Total inicial: $ %.2f%n", p.calcularTotal());

        // 4) Flujo del pedido
        p.asignarRepartidor(d);
        System.out.println("Repartidor asignado: " + d.getNombre() + " | Estado: " + p.getEstado());

        p.despachar();
        System.out.println("Pedido en camino | Estado: " + p.getEstado());

        p.entregar();
        System.out.println("Pedido entregado | Estado: " + p.getEstado());
        System.out.println("¿Repartidor disponible otra vez?: " + d.estaDisponible());
    }
}

/* ======================= CLASES DE DOMINIO ======================= */

class Restaurante {
    private final String nombre;
    private final Map<String, Double> menu;

    public Restaurante(String nombre) {
        if (nombre == null || nombre.isBlank()) {
            throw new IllegalArgumentException("El nombre del restaurante no puede estar vacío.");
        }
        this.nombre = nombre;
        this.menu = new HashMap<>();
    }

    public void agregarItemMenu(String item, double precio) {
        if (item == null || item.isBlank()) {
            throw new IllegalArgumentException("El nombre del ítem no puede estar vacío.");
        }
        if (precio <= 0) {
            throw new IllegalArgumentException("El precio debe ser mayor que 0.");
        }
        menu.put(item, precio);
    }

    public boolean tieneItem(String item) {
        return menu.containsKey(item);
    }

    public double getPrecio(String item) {
        Double p = menu.get(item);
        if (p == null) {
            throw new NoSuchElementException("El ítem '" + item + "' no existe en el menú.");
        }
        return p;
    }

    public String getNombre() { return nombre; }

    public Map<String, Double> getMenu() {
        return Collections.unmodifiableMap(menu);
    }

    @Override
    public String toString() {
        return "Restaurante{" + "nombre='" + nombre + "', menu=" + menu + '}';
    }
}

class Repartidor {
    private final String nombre;
    private boolean disponible;

    public Repartidor(String nombre) {
        if (nombre == null || nombre.isBlank()) {
            throw new IllegalArgumentException("El nombre del repartidor no puede estar vacío.");
        }
        this.nombre = nombre;
        this.disponible = true;
    }

    public void setDisponible(boolean disponible) {
        this.disponible = disponible;
    }

    public boolean estaDisponible() { return disponible; }

    public String getNombre() { return nombre; }
}

class Cliente {
    private final String nombre;
    private final String direccion;
    private final String telefono;

    public Cliente(String nombre, String direccion, String telefono) {
        if (nombre == null || nombre.isBlank()) throw new IllegalArgumentException("El nombre no puede estar vacío.");
        if (direccion == null || direccion.isBlank()) throw new IllegalArgumentException("La dirección no puede estar vacía.");
        if (telefono == null || telefono.isBlank()) throw new IllegalArgumentException("El teléfono no puede estar vacío.");
        this.nombre = nombre;
        this.direccion = direccion;
        this.telefono = telefono;
    }

    public String getNombre() { return nombre; }
    public String getDireccion() { return direccion; }
    public String getTelefono() { return telefono; }

    @Override
    public String toString() {
        return nombre + " (" + direccion + ", " + telefono + ")";
    }
}

enum EstadoPedido {
    CREADO, ASIGNADO, EN_CAMINO, ENTREGADO, CANCELADO
}

class Pedido {
    private static long SEQ = 1;
    private final long id;
    private final Restaurante restaurante;
    private final Cliente cliente;
    private final Map<String, Integer> items = new LinkedHashMap<>();
    private Repartidor repartidor;
    private EstadoPedido estado = EstadoPedido.CREADO;

    public Pedido(Restaurante restaurante, Cliente cliente) {
        if (restaurante == null) throw new IllegalArgumentException("Restaurante no puede ser null.");
        if (cliente == null) throw new IllegalArgumentException("Cliente no puede ser null.");
        this.restaurante = restaurante;
        this.cliente = cliente;
        this.id = SEQ++;
    }

    public void agregarItem(String item, int cantidad) {
        if (estado != EstadoPedido.CREADO) {
            throw new IllegalStateException("No se pueden agregar ítems después de crear el pedido.");
        }
        if (cantidad <= 0) throw new IllegalArgumentException("La cantidad debe ser mayor que 0.");
        if (!restaurante.tieneItem(item)) {
            throw new NoSuchElementException("El ítem '" + item + "' no existe en el menú de " + restaurante.getNombre());
        }
        items.merge(item, cantidad, Integer::sum);
    }

    public double calcularTotal() {
        double total = 0.0;
        for (Map.Entry<String, Integer> e : items.entrySet()) {
            total += restaurante.getPrecio(e.getKey()) * e.getValue();
        }
        return total;
    }

    public void asignarRepartidor(Repartidor r) {
        if (estado != EstadoPedido.CREADO) throw new IllegalStateException("Solo se puede asignar en estado CREADO.");
        if (r == null) throw new IllegalArgumentException("Repartidor no puede ser null.");
        if (!r.estaDisponible()) throw new IllegalStateException("El repartidor no está disponible.");
        this.repartidor = r;
        r.setDisponible(false);
        this.estado = EstadoPedido.ASIGNADO;
    }

    public void despachar() {
        if (estado != EstadoPedido.ASIGNADO) throw new IllegalStateException("Debe estar en ASIGNADO para despachar.");
        this.estado = EstadoPedido.EN_CAMINO;
    }

    public void entregar() {
        if (estado != EstadoPedido.EN_CAMINO) throw new IllegalStateException("Debe estar EN_CAMINO para entregar.");
        this.estado = EstadoPedido.ENTREGADO;
        if (repartidor != null) repartidor.setDisponible(true);
    }

    public void cancelar() {
        if (estado != EstadoPedido.CREADO && estado != EstadoPedido.ASIGNADO) {
            throw new IllegalStateException("Solo se puede cancelar en CREADO o ASIGNADO.");
        }
        this.estado = EstadoPedido.CANCELADO;
        if (repartidor != null) repartidor.setDisponible(true);
    }

    public EstadoPedido getEstado() { return estado; }
    public Repartidor getRepartidor() { return repartidor; }

    @Override
    public String toString() {
        return "Pedido{id=" + id + ", cliente=" + cliente.getNombre() +
                ", restaurante=" + restaurante.getNombre() +
                ", estado=" + estado +
                ", items=" + items + "}";
    }
}
