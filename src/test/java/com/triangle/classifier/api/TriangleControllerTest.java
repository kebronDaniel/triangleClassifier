package com.triangle.classifier.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.triangle.classifier.domain.TriangleClassifier;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@Import(TriangleClassifier.class)
@WebMvcTest
class TriangleControllerTest {

  private static final String URL = "/api/triangles/classification";

  @Autowired private MockMvc mockMvc;

  @ParameterizedTest
  @CsvSource({
    "3,3,3, Equilateral",
    "3.0,3.00,3, Equilateral",
    "3,3,4, Isosceles",
    "4,3.0,3, Isosceles",
    "3,4,3, Isosceles",
    "3,4,5, Scalene",
  })
  void classifyValidTriangles(String a, String b, String c, String type) throws Exception {

    mockMvc
        .perform(get(URL).param("a", a).param("b", b).param("c", c))
        .andExpect(status().isOk())
        .andExpect(content().contentType(MediaType.APPLICATION_JSON))
        .andExpect(jsonPath("$.type").value(type));
  }

  @ParameterizedTest
  @CsvSource(
      delimiter = '|',
      value = {
        "1|2|10| Sides 1, 2 and 10 do not form a triangle: 1 + 2 must be greater than 10.",
        "1|2|3| Sides 1, 2 and 3 do not form a triangle: 1 + 2 must be greater than 3.",
        "0|4|5| Side 'a' must be greater than 0, but was 0.",
        "-3|4|5| Side 'a' must be greater than 0, but was -3.",
        "1|2.0|4| Sides 1, 2.0 and 4 do not form a triangle: 1 + 2.0 must be greater than 4.",
        "1e40|4|5| Side 'a' must have at most 32 significant digits, 32 decimal places and a value no greater than 1e32.",
      })
  void rejectInvalidTrianglesWithCorrectProblemDetail(String a, String b, String c, String detail)
      throws Exception {

    mockMvc
        .perform(get(URL).param("a", a).param("b", b).param("c", c))
        .andExpect(status().isBadRequest())
        .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
        .andExpect(jsonPath("$.title").value("Invalid triangle"))
        .andExpect(jsonPath("$.status").value(400))
        .andExpect(jsonPath("$.detail").value(detail))
        .andExpect(jsonPath("$.instance").value(URL));
  }

  @ParameterizedTest
  @CsvSource(
      delimiter = '|',
      value = {
        "abc|4|5| Parameter 'a' must be a number, but was 'abc'.",
        "NaN|4|5|  Parameter 'a' must be a number, but was 'NaN'.",
        "''|4|14| Parameter 'a' is required.",
        "4|14|| Parameter 'c' is required.",
      })
  void returnBadRequestWhenUsingInvalidParams(String a, String b, String c, String detail)
      throws Exception {

    mockMvc
        .perform(get(URL).param("a", a).param("b", b).param("c", c))
        .andExpect(status().isBadRequest())
        .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
        .andExpect(jsonPath("$.title").value("Invalid request"))
        .andExpect(jsonPath("$.instance").value(URL))
        .andExpect(jsonPath("$.detail").value(detail));
  }

  @Test
  void rejectRepeatedParameter() throws Exception {
    mockMvc
        .perform(get(URL).param("a", "3", "4").param("b", "4").param("c", "5"))
        .andExpect(status().isBadRequest())
        .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
        .andExpect(jsonPath("$.title").value("Invalid request"))
        .andExpect(jsonPath("$.instance").value(URL))
        .andExpect(jsonPath("$.detail").value("Parameter 'a' must be given only once."));
  }

  @Test
  void trimsWhitespaceAroundNumbers() throws Exception {
    mockMvc
        .perform(get(URL).param("a", " 4").param("b", " 5").param("c", "6"))
        .andExpect(status().isOk())
        .andExpect(content().contentType(MediaType.APPLICATION_JSON))
        .andExpect(jsonPath("$.type").value("Scalene"));
  }
}
