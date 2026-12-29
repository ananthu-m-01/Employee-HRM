import { cancelRequest } from './store'
import { notify, notifyFailure } from './toast'

// Takes back your own request, while it is still waiting.
export async function cancelLeave({ id }) {
  try {
    await cancelRequest(id)
    notify('Request cancelled')
  } catch (error) {
    notifyFailure(error.message)
  }
}
