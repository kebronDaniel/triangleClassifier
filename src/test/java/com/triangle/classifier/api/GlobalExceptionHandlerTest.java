package com.triangle.classifier.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.triangle.classifier.domain.Triangle;
import com.triangle.classifier.domain.TriangleClassifier;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(TriangleController.class)
class GlobalExceptionHandlerTest {

  private static final String URL = "/api/triangles/classification";

  @Autowired private MockMvc mockMvc;

  @MockitoBean private TriangleClassifier classifier;

  @Test
  void handleAllUnexpectedException() throws Exception {
    when(classifier.classify(any(Triangle.class)))
        .thenThrow(new IllegalStateException("secret internal message"));

    mockMvc
        .perform(get(URL).param("a", " 4").param("b", " 5").param("c", "6"))
        .andExpect(status().isInternalServerError())
        .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
        .andExpect(
            content()
                .json(
                    """
                    {
                      "title": "Internal server error",
                      "status": 500,
                      "detail": "An unexpected error occurred.",
                      "instance": "/api/triangles/classification"
                    }
                    """,
                    JsonCompareMode.STRICT));
  }

  @Test
  void unknownUrlStays404() throws Exception {
    mockMvc
        .perform(get("/unknownUrl"))
        .andExpect(status().isNotFound())
        .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));
  }

  @Test
  void unknownUrlWithRepeatedParameterStays404() throws Exception {
    mockMvc
        .perform(get("/api/unknown").param("a", "3", "4"))
        .andExpect(status().isNotFound())
        .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));
  }

  @Test
  void wrongMethodStays405() throws Exception {
    mockMvc
        .perform(post(URL))
        .andExpect(status().isMethodNotAllowed())
        .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));
  }
}
