import { useHost, useInlineAssistant } from '@alinha/plugin-sdk'
import { InlineAi } from '@alinha/ui'

/** One fixed question a page offers the assistant: the button's label and the question asked in plain language. */
export interface AiQuestion {
  label: string
  question: string
}

/**
 * AI where the work is: up to three buttons under a page's title, each asking the assistant one fixed question about
 * what the page shows. Read-only and never stored (the conversation is deleted when the answer is closed); labelled
 * as AI-generated with its sources. Nothing shows to someone who may not use the assistant. The page's own figures
 * stay the platform's: the answer only words them (RNF05).
 */
export function PageAi({ questions, className = 'mb-6' }: { questions: readonly [AiQuestion, ...AiQuestion[]]; className?: string }) {
  const { can } = useHost()
  const ai = useInlineAssistant()
  if (!can('conversation', 'write')) return null
  const [first, ...more] = questions
  return <InlineAi className={className} label={first.label} question={first.question} more={more} {...ai} />
}
