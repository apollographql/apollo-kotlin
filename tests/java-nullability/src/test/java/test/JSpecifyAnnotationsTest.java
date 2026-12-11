package test;

import annotations.jspecify.MyQuery;
import annotations.jspecify.type.FindUserInput;
import annotations.jspecify.type.MyInput;
import com.apollographql.apollo.api.CustomScalarAdapters;
import com.apollographql.apollo.api.Optional;
import com.apollographql.apollo.api.json.BufferedSourceJsonReader;
import com.apollographql.apollo.api.json.JsonReader;
import com.apollographql.apollo.api.json.MapJsonWriter;
import okio.Buffer;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.junit.Assert;
import org.junit.Test;

import java.lang.reflect.AnnotatedParameterizedType;
import java.lang.reflect.AnnotatedType;
import java.lang.reflect.Field;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static test.MapUtils.entry;
import static test.MapUtils.mapOf;

@SuppressWarnings("unchecked")
public class JSpecifyAnnotationsTest {
  @Test
  public void serializeVariablesPresent() throws Exception {
    MyQuery query = MyQuery.builder()
        .nullableInt(0)
        .nonNullableInt(1)
        .nonNullableIntWithDefault(2)
        .nullableInput(myInputPresent())
        .nonNullableInput(myInputPresent())
        .nonNullableInputWithDefault(myInputPresent())
        .build();
    MapJsonWriter mapJsonWriter = new MapJsonWriter();
    mapJsonWriter.beginObject();
    query.serializeVariables(mapJsonWriter, CustomScalarAdapters.Empty, false);
    mapJsonWriter.endObject();

    Map<String, Object> expectedJsonMap = mapOf(
        entry("nullableInt", 0),
        entry("nonNullableInt", 1),
        entry("nonNullableIntWithDefault", 2),
        entry("nullableInput", mapOf(
            entry("nullableInt", 3),
            entry("nonNullableInt", 4),
            entry("nonNullableIntWithDefault", 5)
        )),
        entry("nonNullableInput", mapOf(
            entry("nullableInt", 3),
            entry("nonNullableInt", 4),
            entry("nonNullableIntWithDefault", 5)
        )),
        entry("nonNullableInputWithDefault", mapOf(
            entry("nullableInt", 3),
            entry("nonNullableInt", 4),
            entry("nonNullableIntWithDefault", 5)
        ))
    );

    Map<String, Object> actualJsonMap = (Map<String, Object>) mapJsonWriter.root();
    Assert.assertEquals(expectedJsonMap, actualJsonMap);
  }

  @Test
  public void serializeVariablesAbsent() throws Exception {
    MyQuery query = MyQuery.builder()
        .nonNullableInt(1)
        .nonNullableInput(myInputOptionalAbsent())
        .build();
    MapJsonWriter mapJsonWriter = new MapJsonWriter();
    mapJsonWriter.beginObject();
    query.serializeVariables(mapJsonWriter, CustomScalarAdapters.Empty, false);
    mapJsonWriter.endObject();

    Map<String, Object> expectedJsonMap = mapOf(
        entry("nonNullableInt", 1),
        entry("nonNullableInput", mapOf(
            entry("nonNullableInt", 4)
        ))
    );

    Map<String, Object> actualJsonMap = (Map<String, Object>) mapJsonWriter.root();
    Assert.assertEquals(expectedJsonMap, actualJsonMap);
  }

  @Test
  public void serializeVariablesMixed() throws Exception {
    MyQuery query = MyQuery.builder()
        .nullableInt(null)
        .nonNullableInt(1)
        .nonNullableIntWithDefault(2)
        .nullableInput(null)
        .nonNullableInput(myInputMixed())
        .nonNullableInputWithDefault(myInputMixed())
        .build();
    MapJsonWriter mapJsonWriter = new MapJsonWriter();
    mapJsonWriter.beginObject();
    query.serializeVariables(mapJsonWriter, CustomScalarAdapters.Empty, false);
    mapJsonWriter.endObject();

    Map<String, Object> expectedJsonMap = mapOf(
        entry("nullableInt", null),
        entry("nonNullableInt", 1),
        entry("nonNullableIntWithDefault", 2),
        entry("nullableInput", null),
        entry("nonNullableInput", mapOf(
            entry("nullableInt", null),
            entry("nonNullableInt", 4),
            entry("nonNullableIntWithDefault", 5)
        )),
        entry("nonNullableInputWithDefault", mapOf(
            entry("nullableInt", null),
            entry("nonNullableInt", 4),
            entry("nonNullableIntWithDefault", 5)
        ))
    );

    Map<String, Object> actualJsonMap = (Map<String, Object>) mapJsonWriter.root();
    Assert.assertEquals(expectedJsonMap, actualJsonMap);
  }

  @Test
  public void dataAdapter() throws Exception {
    MyQuery query = new MyQuery(Optional.absent(), 0, Optional.absent(), Optional.absent(), myInputOptionalAbsent(), Optional.absent());
    Buffer buffer = new Buffer();
    buffer.writeUtf8("{\n" +
        "          \"nullableInt\": null,\n" +
        "          \"nonNullableInt\": 1,\n" +
        "          \"nullableMyType\": null,\n" +
        "          \"nonNullableMyType\": {\n" +
        "            \"nullableInt\": null,\n" +
        "            \"nonNullableInt\": 2\n" +
        "          }\n" +
        "      }");
    JsonReader jsonReader = new BufferedSourceJsonReader(buffer);
    MyQuery.Data actualData = query.adapter().fromJson(jsonReader, CustomScalarAdapters.Empty);
    Assert.assertEquals(
        new MyQuery.Data(
            /* nullableInt = */ null,
            /* nonNullableInt = */ 1,
            /* nullableMyType = */ null,
            /* nonNullableMyType = */
            new MyQuery.NonNullableMyType(
                /* nullableInt = */ null,
                /* nonNullableInt = */ 2
            ),
            /* nullableListOfNullableString = */ null,
            /* nullableListOfNonNullableString = */ null,
            /* myUnion = */ null,
            /* myEnum = */ null
        ),
        actualData
    );

    buffer = new Buffer();
    buffer.writeUtf8("{\n" +
        "          \"nullableInt\": 0,\n" +
        "          \"nonNullableInt\": 1,\n" +
        "          \"nullableMyType\": {\n" +
        "            \"nullableInt\": 2,\n" +
        "            \"nonNullableInt\": 3\n" +
        "          },\n" +
        "          \"nonNullableMyType\": {\n" +
        "            \"nullableInt\": null,\n" +
        "            \"nonNullableInt\": 4\n" +
        "          }\n" +
        "      }");
    jsonReader = new BufferedSourceJsonReader(buffer);
    actualData = query.adapter().fromJson(jsonReader, CustomScalarAdapters.Empty);
    Assert.assertEquals(
        new MyQuery.Data(
            /* nullableInt = */ 0,
            /* nonNullableInt = */ 1,
            /* nullableMyType = */
            new MyQuery.NullableMyType(
                /* nullableInt = */ 2,
                /* nonNullableInt = */ 3
            ),
            /* nonNullableMyType = */
            new MyQuery.NonNullableMyType(
                /* nullableInt = */ null,
                /* nonNullableInt = */ 4
            ),
            /* nullableListOfNullableString = */ null,
            /* nullableListOfNonNullableString = */ null,
            /* myUnion = */ null,
            /* myEnum = */ null
        ),
        actualData
    );
  }

  @Test
  public void annotationsOnGeneratedTypesAndFields() throws Exception {
    // Top-level generated types must be annotated with @NullMarked
    Assert.assertTrue(MyQuery.class.isAnnotationPresent(NullMarked.class));
    Assert.assertTrue(MyInput.class.isAnnotationPresent(NullMarked.class));
    Assert.assertTrue(FindUserInput.class.isAnnotationPresent(NullMarked.class));

    // JSpecify annotations are TYPE_USE annotations placed on the type, not declaration annotations on the field
    Field nullableIntField = MyQuery.Data.class.getField("nullableInt");
    Assert.assertEquals(0, nullableIntField.getAnnotations().length);
    Assert.assertTrue(nullableIntField.getAnnotatedType().isAnnotationPresent(Nullable.class));
    Assert.assertFalse(nullableIntField.getAnnotatedType().isAnnotationPresent(NonNull.class));

    // Non-nullable fields do not have @NonNull because the enclosing type is @NullMarked
    Field nonNullableIntField = MyQuery.Data.class.getField("nonNullableInt");
    Assert.assertEquals(0, nonNullableIntField.getAnnotations().length);
    Assert.assertFalse(nonNullableIntField.getAnnotatedType().isAnnotationPresent(Nullable.class));
    Assert.assertFalse(nonNullableIntField.getAnnotatedType().isAnnotationPresent(NonNull.class));
  }

  @Test
  public void annotationsOnParameterizedTypesBuildersAndEquals() throws Exception {
    // Type arguments preserve @Nullable on Optional and List element types
    AnnotatedParameterizedType optionalNullableInt =
        (AnnotatedParameterizedType) MyQuery.class.getField("nullableInt").getAnnotatedType();
    Assert.assertFalse(optionalNullableInt.isAnnotationPresent(Nullable.class));
    Assert.assertTrue(optionalNullableInt.getAnnotatedActualTypeArguments()[0].isAnnotationPresent(Nullable.class));
    Assert.assertFalse(optionalNullableInt.getAnnotatedActualTypeArguments()[0].isAnnotationPresent(NonNull.class));

    AnnotatedParameterizedType optionalNonNullInt =
        (AnnotatedParameterizedType) MyQuery.class.getField("nonNullableIntWithDefault").getAnnotatedType();
    Assert.assertFalse(optionalNonNullInt.getAnnotatedActualTypeArguments()[0].isAnnotationPresent(Nullable.class));
    Assert.assertFalse(optionalNonNullInt.getAnnotatedActualTypeArguments()[0].isAnnotationPresent(NonNull.class));

    AnnotatedParameterizedType listOfNullable =
        (AnnotatedParameterizedType) MyQuery.Data.class.getField("nullableListOfNullableString").getAnnotatedType();
    Assert.assertTrue(listOfNullable.isAnnotationPresent(Nullable.class));
    Assert.assertTrue(listOfNullable.getAnnotatedActualTypeArguments()[0].isAnnotationPresent(Nullable.class));

    AnnotatedParameterizedType listOfNonNull =
        (AnnotatedParameterizedType) MyQuery.Data.class.getField("nullableListOfNonNullableString").getAnnotatedType();
    Assert.assertTrue(listOfNonNull.isAnnotationPresent(Nullable.class));
    Assert.assertFalse(listOfNonNull.getAnnotatedActualTypeArguments()[0].isAnnotationPresent(Nullable.class));
    Assert.assertFalse(listOfNonNull.getAnnotatedActualTypeArguments()[0].isAnnotationPresent(NonNull.class));

    // Builder setters carry JSpecify nullability annotations at TYPE_USE locations
    AnnotatedType builderNullableInt =
        MyQuery.Builder.class.getMethod("nullableInt", Integer.class).getAnnotatedParameterTypes()[0];
    Assert.assertTrue(builderNullableInt.isAnnotationPresent(Nullable.class));

    AnnotatedType builderNonNullInput =
        MyQuery.Builder.class.getMethod("nonNullableInput", MyInput.class).getAnnotatedParameterTypes()[0];
    Assert.assertFalse(builderNonNullInput.isAnnotationPresent(Nullable.class));
    Assert.assertFalse(builderNonNullInput.isAnnotationPresent(NonNull.class));

    AnnotatedParameterizedType dataBuilderListParam = (AnnotatedParameterizedType) MyQuery.Data.Builder.class
        .getMethod("nullableListOfNullableString", List.class)
        .getAnnotatedParameterTypes()[0];
    Assert.assertTrue(dataBuilderListParam.isAnnotationPresent(Nullable.class));
    Assert.assertTrue(dataBuilderListParam.getAnnotatedActualTypeArguments()[0].isAnnotationPresent(Nullable.class));

    AnnotatedType inputBuilderNullableInt =
        MyInput.Builder.class.getMethod("nullableInt", Integer.class).getAnnotatedParameterTypes()[0];
    Assert.assertTrue(inputBuilderNullableInt.isAnnotationPresent(Nullable.class));

    // Generated equals(Object) accepts @Nullable under @NullMarked
    Assert.assertTrue(MyQuery.class.getMethod("equals", Object.class).getAnnotatedParameterTypes()[0].isAnnotationPresent(Nullable.class));
    Assert.assertTrue(MyQuery.Data.class.getMethod("equals", Object.class).getAnnotatedParameterTypes()[0].isAnnotationPresent(Nullable.class));
    Assert.assertTrue(MyInput.class.getMethod("equals", Object.class).getAnnotatedParameterTypes()[0].isAnnotationPresent(Nullable.class));
  }

  /**
   * Not a test, but demonstrates annotations on the generated code by displaying warnings in the IDE.
   */
  private void annotationWarnings() {
    List<@Nullable String> listOfNullableString = new ArrayList<>();
    List<@NonNull String> listOfNonNullString = new ArrayList<>();
    MyQuery.Data data = MyQuery.Data.builder()
        .nullableInt(null)
        .nonNullableInt(null) // warning
        .nullableMyType(null)
        .nonNullableMyType(null) // warning
        .nullableListOfNullableString(listOfNonNullString)
        .nullableListOfNonNullableString(listOfNullableString) // warning
        .build();

    Optional<@Nullable Integer> optionalOfNullableInteger = Optional.present(null);
    Optional<@Nullable MyInput> optionalOfNullableMyInput = Optional.present(null);
    MyQuery query = new MyQuery(
        optionalOfNullableInteger,
        0,
        optionalOfNullableInteger,
        optionalOfNullableMyInput,
        myInputPresent(),
        optionalOfNullableMyInput
    );
  }

  @Test
  public void oneOfWithConstructor() {
    FindUserInput findUserInput = new FindUserInput(
        /* email = */ Optional.present("test@example.com"),
        /* name = */ Optional.absent(),
        /* identity = */ Optional.absent(),
        /* friends = */ Optional.absent()
    );

    try {
      new FindUserInput(
          /* email = */ Optional.present("test@example.com"),
          /* name = */ Optional.present("Test User"),
          /* identity = */ Optional.absent(),
          /* friends = */ Optional.absent()
      );
      Assert.fail();
    } catch (IllegalArgumentException e) {
      Assert.assertEquals("@oneOf input must have one field set (got 2)", e.getMessage());
    }

    try {
      new FindUserInput(
          /* email = */ Optional.absent(),
          /* name = */ Optional.absent(),
          /* identity = */ Optional.absent(),
          /* friends = */ Optional.absent()
      );
      Assert.fail();
    } catch (IllegalArgumentException e) {
      Assert.assertEquals("@oneOf input must have one field set (got 0)", e.getMessage());
    }

    try {
      new FindUserInput(
          /* email = */ Optional.present(null),
          /* name = */ Optional.absent(),
          /* identity = */ Optional.absent(),
          /* friends = */ Optional.absent()
      );
      Assert.fail();
    } catch (IllegalArgumentException e) {
      Assert.assertEquals("The value set on @oneOf input field must be non-null", e.getMessage());
    }

    try {
      new FindUserInput(
          /* email = */ Optional.present(null),
          /* name = */ Optional.present("Test User"),
          /* identity = */ Optional.absent(),
          /* friends = */ Optional.absent()
      );
      Assert.fail();
    } catch (IllegalArgumentException e) {
      Assert.assertEquals("@oneOf input must have one field set (got 2)", e.getMessage());
    }
  }

  @Test
  public void oneOfWithBuilder() {
    FindUserInput.builder()
        .email("test@example.com")
        .build();

    try {
      FindUserInput.builder()
          .email("test@example.com")
          .name("Test User")
          .build();
      Assert.fail();
    } catch (IllegalArgumentException e) {
      Assert.assertEquals("@oneOf input must have one field set (got 2)", e.getMessage());
    }

    try {
      FindUserInput.builder()
          .build();
      Assert.fail();
    } catch (IllegalArgumentException e) {
      Assert.assertEquals("@oneOf input must have one field set (got 0)", e.getMessage());
    }

    try {
      FindUserInput.builder()
          .email(null)
          .build();
      Assert.fail();
    } catch (IllegalArgumentException e) {
      Assert.assertEquals("The value set on @oneOf input field must be non-null", e.getMessage());
    }

    try {
      FindUserInput.builder()
          .email(null)
          .name("Test User")
          .build();
      Assert.fail();
    } catch (IllegalArgumentException e) {
      Assert.assertEquals("@oneOf input must have one field set (got 2)", e.getMessage());
    }
  }

  private static MyInput myInputPresent() {
    return MyInput.builder()
        .nullableInt(3)
        .nonNullableInt(4)
        .nonNullableIntWithDefault(5)
        .build();
  }

  private static MyInput myInputOptionalAbsent() {
    return MyInput.builder()
        .nonNullableInt(4)
        .build();
  }

  private static MyInput myInputMixed() {
    return MyInput.builder()
        .nullableInt(null)
        .nonNullableInt(4)
        .nonNullableIntWithDefault(5)
        .build();
  }
}
