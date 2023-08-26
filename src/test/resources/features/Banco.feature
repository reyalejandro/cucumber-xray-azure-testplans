Feature: Beneficios exclusivos de Banco Personas
  Background:
    Given Ingresar a Banco personas

@TEST_RQBD-4
  Scenario: Verifico Categorias de Benificios
    When Entro a "Beneficios"
    Then Valido las "Categorias"