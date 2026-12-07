package org.springframework.samples.petclinic.web;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.samples.petclinic.config.MvcCoreConfig;
import org.springframework.samples.petclinic.service.ClinicService;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.junit.jupiter.web.SpringJUnitWebConfig;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.servlet.HandlerExceptionResolver;

import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.hasProperty;
import static org.hamcrest.Matchers.instanceOf;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Test class for {@link CrashController}
 *
 * @author Colin But
 */
@SpringJUnitWebConfig(MvcCoreConfig.class)
@MockitoBean(types = ClinicService.class)
class CrashControllerTests {

    private final CrashController crashController;

    private final HandlerExceptionResolver handlerExceptionResolver;

    private MockMvc mockMvc;

    @Autowired
    CrashControllerTests(CrashController crashController,
                         HandlerExceptionResolver handlerExceptionResolver) {
        this.crashController = crashController;
        this.handlerExceptionResolver = handlerExceptionResolver;
    }

    @BeforeEach
    void setup() {
        this.mockMvc = MockMvcBuilders
            .standaloneSetup(crashController)
            .setHandlerExceptionResolvers(handlerExceptionResolver)
            .build();
    }

    @Test
    void testTriggerExceptionHtml() throws Exception {
        mockMvc.perform(get("/oups").accept(MediaType.TEXT_HTML))
            .andExpect(status().isInternalServerError())
            .andExpect(view().name("exception"))
            .andExpect(forwardedUrl("exception"))
            .andExpect(model().attribute("problem", allOf(
                instanceOf(ProblemDetail.class),
                hasProperty("status", is(HttpStatus.INTERNAL_SERVER_ERROR.value())),
                hasProperty("title", is(HttpStatus.INTERNAL_SERVER_ERROR.getReasonPhrase()))
            )));
    }

    @Test
    void testTriggerExceptionDefaultAccept() throws Exception {
        mockMvc.perform(get("/oups"))
            .andExpect(status().isInternalServerError())
            .andExpect(view().name("exception"))
            .andExpect(forwardedUrl("exception"))
            .andExpect(model().attributeExists("problem"));
    }

    @Test
    void testTriggerExceptionJson() throws Exception {
        mockMvc.perform(get("/oups").accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isInternalServerError())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(jsonPath("$.status").value(HttpStatus.INTERNAL_SERVER_ERROR.value()))
            .andExpect(jsonPath("$.title").value(HttpStatus.INTERNAL_SERVER_ERROR.getReasonPhrase()));
    }

    @Test
    void testTriggerExceptionProblemJson() throws Exception {
        mockMvc.perform(get("/oups").accept(MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(status().isInternalServerError())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(jsonPath("$.status").value(HttpStatus.INTERNAL_SERVER_ERROR.value()))
            .andExpect(jsonPath("$.title").value(HttpStatus.INTERNAL_SERVER_ERROR.getReasonPhrase()));
    }
}
