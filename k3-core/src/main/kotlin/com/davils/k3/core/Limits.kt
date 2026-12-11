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

package com.davils.k3.core

/**
 * The limits of S3 that every value of K3 is checked against before it is used.
 *
 * @since 1.0.0
 */
public object Limits {
    /**
     * The most characters of a bucket name that K3 accepts; S3 itself allows 63, compatible servers up to 255.
     *
     * @since 1.0.0
     */
    public const val MAX_BUCKET_NAME_LENGTH: Int = 255

    /**
     * The most bytes of an object key in UTF-8.
     *
     * @since 1.0.0
     */
    public const val MAX_OBJECT_KEY_BYTES: Int = 1_024

    /**
     * The most bytes of the user metadata of one object, counting every key and value in UTF-8.
     *
     * @since 1.0.0
     */
    public const val MAX_METADATA_BYTES: Int = 2_048

    /**
     * The most characters of an identifier S3 hands out, such as an entity tag, a version or an upload.
     *
     * @since 1.0.0
     */
    public const val MAX_IDENTIFIER_LENGTH: Int = 1_024

    /**
     * The first part number of a multipart upload.
     *
     * @since 1.0.0
     */
    public const val FIRST_PART_NUMBER: Int = 1

    /**
     * The last part number of a multipart upload.
     *
     * @since 1.0.0
     */
    public const val LAST_PART_NUMBER: Int = 10_000
}
