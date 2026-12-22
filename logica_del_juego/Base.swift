// Esqueleto propio para el tributo (SpriteKit / Swift). Sin compilar ni probar.
import Foundation

enum Vista: Int { case frente = 1, derecha, atras, izquierda }
enum Pestana { case piso2, piso1, ventilacion, temperatura }

struct Enemigo {
    let nombre: String
    let intervalo: TimeInterval
    var nivel: Int            // 0...20
    var paso = 0
    var acumulado: TimeInterval = 0

    mutating func actualizar(_ dt: TimeInterval) {
        acumulado += dt
        guard acumulado >= intervalo else { return }
        acumulado -= intervalo
        if Int.random(in: 0..<20) < nivel { paso += 1 }   // aquí van tus rutas
    }
}

struct Noche {
    var vista = Vista.frente
    var camarasArriba = false
    var pestana = Pestana.piso2
    var escondido = false
    var minutos = 0
    var asfixia = 0.0
    var tasaAsfixia = 0.0
    var enemigos: [Enemigo]
    private var relojAcumulado: TimeInterval = 0
    private var aireAcumulado: TimeInterval = 0

    init(enemigos: [Enemigo]) { self.enemigos = enemigos }

    var ganada: Bool { minutos >= 6 * 60 }

    mutating func girar(_ sentido: Int) {          // +1 derecha, -1 izquierda
        guard !camarasArriba, !escondido else { return }
        vista = Vista(rawValue: (vista.rawValue - 1 + sentido + 4) % 4 + 1)!
    }

    mutating func monitor(subir: Bool) {
        guard vista == .frente, !escondido else { return }
        camarasArriba = subir
    }

    mutating func actualizar(_ dt: TimeInterval) {
        relojAcumulado += dt
        while relojAcumulado >= 1 { relojAcumulado -= 1; minutos += 1 }

        for i in enemigos.indices { enemigos[i].actualizar(dt) }

        aireAcumulado += dt
        let cada = tasaAsfixia >= 2 ? 0.2 : 0.3
        if aireAcumulado >= cada {
            aireAcumulado -= cada
            asfixia = max(0, asfixia + (tasaAsfixia >= 1 ? tasaAsfixia : -1))
        }
    }
}
