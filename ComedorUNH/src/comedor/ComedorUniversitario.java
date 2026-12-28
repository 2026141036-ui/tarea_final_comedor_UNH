package comedor;

import java.io.*;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.Iterator;
import java.util.NoSuchElementException;
import java.util.Scanner;
import org.junit.*;
import org.junit.rules.TemporaryFolder;
import org.neodatis.odb.*;
import static org.junit.Assert.*;

/** Sistema de Control de Comedor Universitario: estructuras, persistencia, reglas, menú y pruebas. */
public class ComedorUniversitario {
    /** Comensal registrado. */
    static class Estudiante {
        private final String codigo, nombre, escuela;
        public Estudiante(String codigo, String nombre, String escuela) {
            this.codigo = codigo; this.nombre = nombre; this.escuela = escuela;
        }
        public String getCodigo() { return codigo; }
        public String getNombre() { return nombre; }
        public String getEscuela() { return escuela; }
        @Override public String toString() { return codigo + " | " + nombre + " | " + escuela; }
    }

    /** Ración entregada. La fecha usa formato AAAA-MM-DD. */
    static class Atencion {
        private final String codigo, fecha, servicio;
        public Atencion(String codigo, String fecha, String servicio) {
            this.codigo = codigo; this.fecha = fecha; this.servicio = servicio;
        }
        public String getCodigo() { return codigo; }
        public String getFecha() { return fecha; }
        public String getServicio() { return servicio; }
        @Override public String toString() { return fecha + " | " + servicio + " | " + codigo; }
    }

    /** Lista enlazada simple. Insertar al final y al inicio: O(1); recorrer: O(n). */
    static class ListaEnlazada<T> implements Iterable<T> {
        private static class Nodo<T> {
            T dato; Nodo<T> sig;
            Nodo(T d) { dato = d; }
        }
        private Nodo<T> cabeza, cola;
        private int n;

        public void agregar(T d) {
            Nodo<T> x = new Nodo<>(d);
            if (cabeza == null) cabeza = x; else cola.sig = x;
            cola = x; n++;
        }
        public void agregarInicio(T d) {
            Nodo<T> x = new Nodo<>(d);
            x.sig = cabeza; cabeza = x;
            if (cola == null) cola = x;
            n++;
        }
        public T quitarPrimero() {
            if (cabeza == null) throw new NoSuchElementException("Estructura vacía");
            T d = cabeza.dato; cabeza = cabeza.sig; n--;
            if (cabeza == null) cola = null;
            return d;
        }
        public boolean eliminar(T d) {
            Nodo<T> ant = null;
            for (Nodo<T> a = cabeza; a != null; ant = a, a = a.sig) {
                if (!a.dato.equals(d)) continue;
                if (ant == null) cabeza = a.sig; else ant.sig = a.sig;
                if (a == cola) cola = ant;
                n--; return true;
            }
            return false;
        }
        public int tamano() { return n; }
        public boolean vacia() { return n == 0; }
        public Iterator<T> iterator() {
            return new Iterator<T>() {
                private Nodo<T> a = cabeza;
                public boolean hasNext() { return a != null; }
                public T next() {
                    if (a == null) throw new NoSuchElementException();
                    T d = a.dato; a = a.sig; return d;
                }
            };
        }
    }

    /** TAD Cola (FIFO) sobre lista enlazada. Operaciones O(1). */
    static class Cola<T> {
        private final ListaEnlazada<T> l = new ListaEnlazada<>();
        public void encolar(T d) { l.agregar(d); }
        public T desencolar() { return l.quitarPrimero(); }
        public boolean contiene(T d) { for (T x : l) if (x.equals(d)) return true; return false; }
        public boolean vacia() { return l.vacia(); }
        public int tamano() { return l.tamano(); }
    }

    /** TAD Pila (LIFO) sobre lista enlazada. Operaciones O(1). */
    static class Pila<T> {
        private final ListaEnlazada<T> l = new ListaEnlazada<>();
        public void apilar(T d) { l.agregarInicio(d); }
        public T desapilar() { return l.quitarPrimero(); }
        public boolean vacia() { return l.vacia(); }
    }

    /** Tabla hash con encadenamiento; búsqueda O(1) promedio. Duplica su tamaño si la carga supera 0.75. */
    static class TablaHash<V> {
        private static class Par<V> {
            final String k; V v;
            Par(String k, V v) { this.k = k; this.v = v; }
        }
        private ListaEnlazada<Par<V>>[] t = crear(11);
        private int n;

        @SuppressWarnings("unchecked")
        private ListaEnlazada<Par<V>>[] crear(int m) {
            ListaEnlazada<Par<V>>[] a = new ListaEnlazada[m];
            for (int i = 0; i < m; i++) a[i] = new ListaEnlazada<>();
            return a;
        }
        private int indice(String k) { return (k.hashCode() & 0x7fffffff) % t.length; }

        public void poner(String k, V v) {
            for (Par<V> p : t[indice(k)]) if (p.k.equals(k)) { p.v = v; return; }
            t[indice(k)].agregar(new Par<>(k, v));
            if (++n > t.length * 0.75) redimensionar();
        }
        public V obtener(String k) {
            for (Par<V> p : t[indice(k)]) if (p.k.equals(k)) return p.v;
            return null;
        }
        public int tamano() { return n; }
        private void redimensionar() {
            ListaEnlazada<Par<V>>[] viejo = t;
            t = crear(viejo.length * 2 + 1);
            for (ListaEnlazada<Par<V>> l : viejo) for (Par<V> p : l) t[indice(p.k)].agregar(p);
        }
    }

    /** Ordenamiento y búsqueda implementados sin usar la biblioteca. */
    static final class Algoritmos {
        private Algoritmos() { }

        /** MergeSort estable, O(n log n) tiempo y O(n) espacio. */
        public static <T> void mergeSort(T[] a, Comparator<? super T> c) {
            ordenar(a, a.clone(), 0, a.length - 1, c);
        }
        private static <T> void ordenar(T[] a, T[] aux, int ini, int fin, Comparator<? super T> c) {
            if (ini >= fin) return;
            int m = (ini + fin) / 2;
            ordenar(a, aux, ini, m, c);
            ordenar(a, aux, m + 1, fin, c);
            System.arraycopy(a, ini, aux, ini, fin - ini + 1);
            int i = ini, j = m + 1;
            for (int k = ini; k <= fin; k++) {
                if (i > m) a[k] = aux[j++];
                else if (j > fin || c.compare(aux[i], aux[j]) <= 0) a[k] = aux[i++];
                else a[k] = aux[j++];
            }
        }
        /** Búsqueda binaria O(log n) sobre un arreglo ordenado; devuelve el índice o -1. */
        public static <T extends Comparable<T>> int busquedaBinaria(T[] a, T x) {
            int ini = 0, fin = a.length - 1;
            while (ini <= fin) {
                int m = (ini + fin) >>> 1, r = a[m].compareTo(x);
                if (r == 0) return m;
                if (r < 0) ini = m + 1; else fin = m - 1;
            }
            return -1;
        }
    }

    /** Base de datos orientada a objetos NeoDatis (API 1.9). */
    static class RepositorioNeodatis {
        private final File f;
        public RepositorioNeodatis(String ruta) { f = new File(ruta); }

        public void cargar(ListaEnlazada<Estudiante> e, ListaEnlazada<Atencion> a) {
            if (!f.exists()) return;
            ODB db = ODBFactory.open(f.getPath());
            try {
                Objects<Estudiante> es = db.getObjects(Estudiante.class);
                while (es.hasNext()) e.agregar(es.next());
                Objects<Atencion> as = db.getObjects(Atencion.class);
                while (as.hasNext()) a.agregar(as.next());
            } catch (Exception x) {
                throw new IllegalStateException("No se pudo leer NeoDatis", x);
            } finally { cerrar(db); }
        }
        public void guardar(ListaEnlazada<Estudiante> e, ListaEnlazada<Atencion> a) {
            File tmp = new File(f.getPath() + ".tmp");
            try {
                if (tmp.exists() && !tmp.delete()) throw new IOException("No se pudo borrar temporal");
                ODB db = ODBFactory.open(tmp.getPath());
                try {
                    for (Estudiante x : e) db.store(x);
                    for (Atencion x : a) db.store(x);
                } finally { cerrar(db); }
                java.nio.file.Files.move(tmp.toPath(), f.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            } catch (Exception x) { throw new IllegalStateException("No se pudo guardar en NeoDatis", x); }
        }
        private void cerrar(ODB db) {
            try { db.close(); } catch (Exception x) { throw new IllegalStateException(x); }
        }
    }

    /** Reglas del comedor: registro, cupo, una ración por servicio y día, turnos y anulación. */
    static class Comedor {
        private final RepositorioNeodatis repo;
        private final int cupo;
        private final ListaEnlazada<Estudiante> estudiantes = new ListaEnlazada<>();
        private final ListaEnlazada<Atencion> atenciones = new ListaEnlazada<>();
        private final TablaHash<Estudiante> indice = new TablaHash<>();
        private final Cola<String> turnos = new Cola<>();
        private final Pila<Atencion> historial = new Pila<>();

        public Comedor(RepositorioNeodatis repo, int cupo) {
            this.repo = repo; this.cupo = cupo;
            repo.cargar(estudiantes, atenciones);
            for (Estudiante e : estudiantes) indice.poner(e.getCodigo(), e);
        }
        public void registrar(String codigo, String nombre, String escuela) {
            for (String s : new String[] {codigo, nombre, escuela})
                exigir(s != null && !s.trim().isEmpty() && !s.matches("(?s).*[;\\r\\n].*"), "Dato vacío o con ';'");
            exigir(indice.obtener(codigo) == null, "El código ya está registrado");
            Estudiante e = new Estudiante(codigo, nombre, escuela);
            estudiantes.agregar(e); indice.poner(codigo, e); guardar();
        }
        public Estudiante buscar(String codigo) { return indice.obtener(codigo); }

        public void hacerCola(String codigo) {
            exigir(buscar(codigo) != null, "Estudiante no registrado");
            exigir(!turnos.contiene(codigo), "Ya está en la cola");
            turnos.encolar(codigo);
        }
        /** Atiende al primero de la cola; si no le corresponde ración, sale de la cola. */
        public Atencion atender(String fecha, String servicio) {
            exigir(!turnos.vacia(), "No hay nadie en la cola");
            exigir(entregadas(fecha, servicio) < cupo, "Cupo agotado");
            String codigo = turnos.desencolar();
            for (Atencion a : atenciones)
                exigir(!(a.getCodigo().equals(codigo) && a.getFecha().equals(fecha)
                        && a.getServicio().equals(servicio)), codigo + " ya recibió esta ración");
            Atencion a = new Atencion(codigo, fecha, servicio);
            atenciones.agregar(a); historial.apilar(a); guardar();
            return a;
        }
        /** Anula la última atención hecha en esta sesión. */
        public Atencion anularUltima() {
            exigir(!historial.vacia(), "No hay atenciones que anular");
            Atencion a = historial.desapilar();
            atenciones.eliminar(a); guardar();
            return a;
        }
        public int entregadas(String fecha, String servicio) {
            int n = 0;
            for (Atencion a : atenciones)
                if (a.getFecha().equals(fecha) && a.getServicio().equals(servicio)) n++;
            return n;
        }
        public Estudiante[] ordenadosPorNombre() {
            Estudiante[] v = new Estudiante[estudiantes.tamano()];
            int i = 0;
            for (Estudiante e : estudiantes) v[i++] = e;
            Algoritmos.mergeSort(v, (x, y) -> x.getNombre().compareToIgnoreCase(y.getNombre()));
            return v;
        }
        /** Ordena los códigos y aplica búsqueda binaria (demostración frente al hash). */
        public int posicionPorCodigo(String codigo) {
            String[] v = new String[estudiantes.tamano()];
            int i = 0;
            for (Estudiante e : estudiantes) v[i++] = e.getCodigo();
            Algoritmos.mergeSort(v, String::compareTo);
            return Algoritmos.busquedaBinaria(v, codigo);
        }
        private void guardar() { repo.guardar(estudiantes, atenciones); }
        private static void exigir(boolean ok, String mensaje) {
            if (!ok) throw new IllegalArgumentException(mensaje);
        }
    }

    // ===== Menú =====
    private static final Scanner in = new Scanner(System.in);
    private static String pedir(String t) { System.out.print(t + ": "); return in.nextLine().trim(); }

    public static void main(String[] args) {
        RepositorioNeodatis r = new RepositorioNeodatis("comedor.neodatis");
        Comedor c = new Comedor(r, 200);
        String[] servicios = {"DESAYUNO", "ALMUERZO", "CENA"};
        while (true) {
            System.out.println("\n1 Registrar  2 Buscar  3 Hacer cola  4 Atender  5 Anular última"
                    + "\n6 Listar por nombre  7 Raciones de hoy  0 Salir");
            try {
                String op = pedir("Opción"), hoy = LocalDate.now().toString();
                switch (op) {
                    case "1": c.registrar(pedir("Código"), pedir("Nombre"), pedir("Escuela"));
                              System.out.println("Registrado"); break;
                    case "2": Estudiante e = c.buscar(pedir("Código"));
                              System.out.println(e == null ? "No existe" : e.toString()); break;
                    case "3": c.hacerCola(pedir("Código")); System.out.println("En cola"); break;
                    case "4": int s = Integer.parseInt(pedir("Servicio (1 desayuno, 2 almuerzo, 3 cena)"));
                              if (s < 1 || s > 3) throw new IllegalArgumentException("Servicio inválido");
                              System.out.println("Atendido: " + c.atender(hoy, servicios[s - 1])); break;
                    case "5": System.out.println("Anulada: " + c.anularUltima()); break;
                    case "6": for (Estudiante x : c.ordenadosPorNombre()) System.out.println(x); break;
                    case "7": for (String v : servicios) System.out.println(v + ": " + c.entregadas(hoy, v)); break;
                    case "0": return;
                    default: System.out.println("Opción inválida");
                }
            } catch (IllegalArgumentException x) { System.out.println("Aviso: " + x.getMessage()); }
        }
    }

    // ===== Pruebas JUnit =====
    @Rule public TemporaryFolder dir = new TemporaryFolder();
    private Comedor nuevo(int cupo) {
        Comedor c = new Comedor(new RepositorioNeodatis(dir.getRoot() + "/d.neodatis"), cupo);
        if (c.buscar("A1") == null) { c.registrar("A1", "Zoe", "Sistemas"); c.registrar("A2", "Ana", "Sistemas"); }
        return c;
    }
    @Test public void colaYPila() {
        Cola<Integer> c = new Cola<>(); c.encolar(1); c.encolar(2);
        Pila<Integer> p = new Pila<>(); p.apilar(1); p.apilar(2);
        assertEquals(Integer.valueOf(1), c.desencolar());
        assertEquals(Integer.valueOf(2), p.desapilar());
    }
    @Test public void hashRedimensiona() {
        TablaHash<Integer> t = new TablaHash<>();
        for (int i = 0; i < 100; i++) t.poner("k" + i, i);
        assertEquals(100, t.tamano());
        assertEquals(Integer.valueOf(57), t.obtener("k57"));
        assertNull(t.obtener("nada"));
    }
    @Test public void ordenaYBusca() {
        Comedor c = nuevo(5);
        assertEquals("Ana", c.ordenadosPorNombre()[0].getNombre());
        assertEquals(1, c.posicionPorCodigo("A2"));
        assertEquals(-1, c.posicionPorCodigo("X"));
    }
    @Test(expected = IllegalArgumentException.class) public void noDuplicaCodigo() {
        nuevo(5).registrar("A1", "Otro", "Civil");
    }
    @Test public void unaRacionPorServicioYAnulacion() {
        Comedor c = nuevo(5);
        c.hacerCola("A1"); c.atender("2026-12-27", "CENA");
        c.hacerCola("A1");
        assertThrows(IllegalArgumentException.class, () -> c.atender("2026-12-27", "CENA"));
        c.anularUltima();
        assertEquals(0, c.entregadas("2026-12-27", "CENA"));
    }
    @Test public void respetaCupo() {
        Comedor c = nuevo(1);
        c.hacerCola("A1"); c.hacerCola("A2"); c.atender("2026-12-27", "CENA");
        assertThrows(IllegalArgumentException.class, () -> c.atender("2026-12-27", "CENA"));
    }
    @Test public void persisteEnNeodatis() {
        String ruta = dir.getRoot() + "/d.neodatis";
        Comedor c = new Comedor(new RepositorioNeodatis(ruta), 5);
        c.registrar("A1", "Zoe", "Sistemas"); c.hacerCola("A1"); c.atender("2026-12-27", "CENA");
        Comedor otro = new Comedor(new RepositorioNeodatis(ruta), 5);
        assertEquals("Zoe", otro.buscar("A1").getNombre());
        assertEquals(1, otro.entregadas("2026-12-27", "CENA"));
    }
}
