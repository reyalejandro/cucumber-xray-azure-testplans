package steps;

import constants.Navegador;
import driverConfig.DriverContext;
import io.cucumber.java.en.Given;
import util.MetodosGenericos;

import static constants.Constant.URL_BANCO;
import static org.junit.Assert.assertEquals;

public class BackgroundBanco {

    @Given("Ingresar a Banco personas")
    public void ingresarABancoPersonas() {
        DriverContext.setUp(Navegador.Chrome, URL_BANCO);
        MetodosGenericos.esperar(2);
        String url = DriverContext.getDriver().getCurrentUrl();
        assertEquals(URL_BANCO, url);
    }

}
