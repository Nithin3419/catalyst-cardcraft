import { useParams } from 'react-router-dom'

export default function StatusPage() {
  const { applicationId } = useParams()

  return (
    <section>
      <h1>Application status</h1>
      <p>The result for application {applicationId} will go here.</p>
    </section>
  )
}
