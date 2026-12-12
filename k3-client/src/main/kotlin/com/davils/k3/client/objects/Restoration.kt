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

package com.davils.k3.client.objects

/**
 * What a request to restore an archived object did.
 *
 * @since 1.0.0
 */
public enum class Restoration {
    /**
     * The restoration started; the copy is readable once it ends.
     *
     * @since 1.0.0
     */
    Started,

    /**
     * The object was restored already; the request extended the life of the copy.
     *
     * @since 1.0.0
     */
    Restored,
}
