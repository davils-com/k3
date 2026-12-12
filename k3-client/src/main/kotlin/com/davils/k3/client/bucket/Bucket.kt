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

package com.davils.k3.client.bucket

import com.davils.k3.client.internal.execution.Executor
import com.davils.k3.client.objects.ObjectAccess
import com.davils.k3.client.objects.ObjectLocks
import com.davils.k3.client.objects.ObjectStorage
import com.davils.k3.client.objects.ObjectTagging
import com.davils.k3.client.objects.Objects
import com.davils.k3.client.presign.Presigner
import com.davils.k3.client.settings.BucketSettings
import com.davils.k3.client.uploads.Uploads
import com.davils.k3.core.model.BucketName

/**
 * One bucket and what lives in it.
 *
 * @property name the bucket.
 * @since 1.0.0
 */
public class Bucket internal constructor(public val name: BucketName, executor: Executor) {
    /**
     * Its objects.
     *
     * @since 1.0.0
     */
    public val objects: Objects = Objects(name, executor)

    /**
     * Its multipart uploads.
     *
     * @since 1.0.0
     */
    public val uploads: Uploads = Uploads(name, executor)

    /**
     * The presigner of its objects.
     *
     * @since 1.0.0
     */
    public val presigner: Presigner = Presigner(name, executor)

    /**
     * The tags of its objects.
     *
     * @since 1.0.0
     */
    public val tagging: ObjectTagging = ObjectTagging(name, executor)

    /**
     * The retention and legal holds of its objects.
     *
     * @since 1.0.0
     */
    public val locks: ObjectLocks = ObjectLocks(name, executor)

    /**
     * The access control lists of its objects.
     *
     * @since 1.0.0
     */
    public val access: ObjectAccess = ObjectAccess(name, executor)

    /**
     * The attributes, restoration, selection and torrents of its objects.
     *
     * @since 1.0.0
     */
    public val storage: ObjectStorage = ObjectStorage(name, executor)

    /**
     * Its settings.
     *
     * @since 1.0.0
     */
    public val settings: BucketSettings = BucketSettings(name, executor)

    override fun toString(): String = "Bucket(${name.value})"
}
