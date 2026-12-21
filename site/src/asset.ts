/** URL of a file in /public, respecting the deploy base path. */
export const asset = (path: string): string => `${import.meta.env.BASE_URL}${path}`
