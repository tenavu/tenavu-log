/*
 * The extension Mule applications declare. Why: it fixes the public names (extension, XML
 * prefix and namespace), which cannot change after the first publication. It has no
 * configuration element on purpose: the data policy is a file on the classpath (ADR 1).
 */
package com.tenavu.log;

import org.mule.runtime.extension.api.annotation.Extension;
import org.mule.runtime.extension.api.annotation.Operations;
import org.mule.runtime.extension.api.annotation.dsl.xml.Xml;
import org.mule.sdk.api.annotation.JavaVersionSupport;
import org.mule.sdk.api.meta.JavaVersion;

/** Structured logging following the tenavu contract. */
@Extension(name = "Tenavu Log", vendor = "Tenavu")
// Set explicitly: the default namespace would be under mulesoft.org.
@Xml(prefix = "tenavu-log", namespace = "http://tenavu.com/schema/mule/tenavu-log")
@JavaVersionSupport({JavaVersion.JAVA_17})
@Operations(LogOperations.class)
public class TenavuLogExtension {
}
