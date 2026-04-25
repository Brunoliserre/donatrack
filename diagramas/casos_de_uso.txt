@startuml
left to right direction

actor "Donante" as DN
actor "Entidad Beneficiaria" as EB
actor "Administrador" as AD

rectangle "DonaTrack" {
  usecase "Registrarse" as UC1
  usecase "Iniciar sesión" as UC2
  usecase "Registrar donación" as UC3
  usecase "Registrar necesidad" as UC4
  usecase "Ver estado de donaciones" as UC5
  usecase "Confirmar recepción de donación" as UC6
  usecase "Registrar donante" as UC7
  usecase "Actualizar estado donaciones" as UC8
  usecase "Asignar donación a entidad" as UC9
  usecase "Administrar camiones" as UC10
  usecase "Importar donantes" as UC11
}

DN -- UC1
DN -- UC2
EB -- UC2
UC2 -- AD 
UC3 -- AD
EB -- UC4
EB -- UC5
DN -- UC6
EB -- UC6
UC7 -- AD
UC8 -- AD
UC9 -- AD
UC10 -- AD
UC11 -- AD
@enduml
