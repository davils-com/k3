/*
 * Copyright 2026 Davils
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.davils.k3.core.xml

import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kxml.core.XmlDoctype
import com.davils.kxml.core.emit.XmlEmitOptions
import com.davils.kxml.core.limit.XmlLimits
import com.davils.kxml.serialization.XmlFormat
import com.davils.kxml.serialization.XmlNamespaceMatching
import com.davils.kxml.serialization.XmlNamingStrategy
import com.davils.kxml.serialization.XmlPolymorphism
import com.davils.kxml.serialization.xmlFormat

/**
 * The XML of S3: the documents of the namespace [NAMESPACE], with elements in Pascal case, unknown elements ignored so
 * that new fields of AWS never break a client, `xsi:type` for the kinds of a grantee, no document type declaration
 * and the limits kxml sets for untrusted input.
 *
 * @since 1.0.0
 */
@DavilsInternal
public object S3Xml {
    /**
     * The namespace of the documents of S3.
     *
     * @since 1.0.0
     */
    public const val NAMESPACE: String = "http://s3.amazonaws.com/doc/2006-03-01/"

    /**
     * The format that reads and writes the documents of S3.
     *
     * @since 1.0.0
     */
    public val format: XmlFormat = xmlFormat {
        namespace = NAMESPACE
        namespaceMatching = XmlNamespaceMatching.LocalName
        namingStrategy = XmlNamingStrategy.PascalCase
        isUnknownElementIgnored = true
        isDefaultEncoded = false
        polymorphism = XmlPolymorphism.SchemaType
        xml {
            doctype = XmlDoctype.Refuse
            limits = XmlLimits.Untrusted
            emitter = XmlEmitOptions.Compact
        }
    }
}
